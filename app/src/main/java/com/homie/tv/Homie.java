package com.homie.tv;

import android.content.Context;
import android.media.AudioRecord;
import android.os.*;
import android.speech.tts.TextToSpeech;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Ties it together: hear, understand, do. Lives as long as the app does. */
final class Homie implements Pilot.Host {
    interface View { void state(String s); void heard(String s); void line(String s, boolean bad); void level(float v); void ask(String q, java.util.function.Consumer<Boolean> done); }

    private static Homie me;
    static synchronized Homie get(Context c) { if (me == null) me = new Homie(c.getApplicationContext()); return me; }

    final Context ctx; final Tv tv; final Brain brain; final Ears ears; final Pilot pilot; final Google google; final Remote remote = new Remote();
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextToSpeech voice; private boolean canSpeak;
    volatile View view; volatile boolean busy, handsFree; private volatile boolean tapped;
    private Thread listening;

    private Homie(Context c) {
        ctx = c; tv = new Tv(c); brain = new Brain(c); ears = new Ears(c); google = new Google(c); pilot = new Pilot(c, tv, this);
        voice = new TextToSpeech(c, s -> { canSpeak = s == TextToSpeech.SUCCESS; if (canSpeak) voice.setLanguage(new Locale("en", "IN")); });
        work.execute(() -> { try { state("Waking up"); brain.start(); state("Ready"); } catch (Exception e) { line(e.getMessage(), true); state("Not ready"); } });
    }

    private void show(java.util.function.Consumer<View> f) { ui.post(() -> { View v = view; if (v != null) f.accept(v); }); }
    void state(String s) { show(v -> v.state(s)); }
    void line(String s, boolean bad) { show(v -> v.line(s, bad)); }
    @Override public void say(String s) { line(s, false); }
    private void speak(String s) { if (canSpeak) voice.speak(s, TextToSpeech.QUEUE_FLUSH, null, "h"); }

    @Override public boolean confirm(String q) {
        if (view == null) { line("Open the app to confirm: " + q, true); speak("Open the app to confirm."); return false; }
        CompletableFuture<Boolean> f = new CompletableFuture<>();
        speak(q); show(v -> v.ask(q, f::complete));
        try { return f.get(30, TimeUnit.SECONDS); } catch (Exception e) { return false; }
    }

    /** Runs a command in words. */
    void command(String said) {
        String c = Words.clean(said), w = Words.afterWake(said);
        String cmd = w == null ? c : w;
        if (cmd.isEmpty()) return;
        show(v -> v.heard(cmd));
        busy = true;
        work.execute(() -> {
            long t = SystemClock.elapsedRealtime();
            try {
                state("Thinking");
                List<JSONObject> steps;
                try { steps = brain.think(cmd); } catch (JSONException e) { throw new Pilot.Stuck("I didn't get that. Say it another way."); }
                android.util.Log.i("Homie", "think ms " + (SystemClock.elapsedRealtime() - t) + " steps " + steps);
                if (steps.isEmpty()) { line("That didn't sound like a TV command.", true); return; }
                state("Working");
                pilot.run(steps);
                line("Done", false);
            } catch (Exception e) {
                String m = e.getMessage() == null ? "Something went wrong." : e.getMessage();
                android.util.Log.w("Homie", "failed " + m);
                line(m, true); speak(m);
            } finally { busy = false; state(handsFree ? "Say \"Hey Homie\"" : "Ready"); }
        });
    }

    void stopAll() { pilot.stop = true; if (!handsFree) ears.run = false; }

    String lang() { return ctx.getSharedPreferences("s", 0).getString("lang", "en-IN"); }
    void setLang(String l) { ctx.getSharedPreferences("s", 0).edit().putString("lang", l).apply(); }

    /** One tap on the mic: the next sentence is a command. A second tap ends it early. */
    void tapToTalk() {
        if (remote.listening()) { remote.finish(); return; }
        if (google.listening()) { google.finish(); return; }
        tapped = true; ears.poke = true;
        if (listening == null || !listening.isAlive()) listen();
        state("Listening");
    }

    void setHandsFree(boolean on) {
        handsFree = on;
        if (on) { if (listening == null || !listening.isAlive()) listen(); state("Say \"Hey Homie\""); } else { ears.run = false; state("Ready"); }
    }

    private void rest() { state(handsFree ? "Say \"Hey Homie\"" : "Ready"); }

    private void listen() {
        ears.run = true;
        listening = new Thread(() -> {
            AudioRecord mic = null;
            try {
                do {
                    if (tapped) { mic = close(mic); tapped = false; ears.poke = false; hearCommand("", true); continue; }
                    if (busy || canSpeak && voice.isSpeaking()) { Thread.sleep(150); continue; }
                    if (mic == null) mic = Ears.mic();
                    short[] pcm = ears.sentence(mic, 0, v -> show(x -> x.level(v)));
                    if (pcm == null || busy) continue;
                    String s = ears.write(pcm), after = s.isEmpty() ? null : Words.afterWake(s);
                    if (after == null) continue;
                    mic = close(mic);
                    hearCommand(after, false);
                } while (ears.run && handsFree || tapped);
            } catch (Exception e) { line(e.getMessage() == null ? "I can't use the microphone." : e.getMessage(), true); state("Ready"); }
            finally { close(mic); show(v -> v.level(0)); }
        }, "ears");
        listening.start();
    }

    private static AudioRecord close(AudioRecord m) { if (m != null) { try { m.stop(); } catch (IllegalStateException ignored) { } m.release(); } return null; }

    /** Google hears the command. Without Google, the small offline model does its best. */
    private void hearCommand(String offlineGuess, boolean tappedMic) throws Exception {
        state("Listening");
        String said;
        // Tapped while another phone controls this one: that phone's microphone is the one near the user.
        if (tappedMic && remote.connected()) {
            try {
                List<String> g = remote.listen(lang(), w -> show(v -> v.heard(w)), l -> show(v -> v.level(l)));
                said = Words.best(g);
                android.util.Log.i("Homie", "remote " + lang() + " " + g + " -> " + said);
                show(v -> v.level(0));
                if (said.trim().isEmpty()) { line("I didn't hear anything.", true); rest(); } else command(said);
                return;
            } catch (Remote.Told e) { line(e.getMessage(), true); rest(); return; }
            catch (Remote.Gone e) { android.util.Log.w("Homie", "remote gone, using this phone's mic"); }
        }
        try {
            List<String> g = google.listen(lang(), w -> show(v -> v.heard(w)), l -> show(v -> v.level(l)));
            said = Words.best(g);
            android.util.Log.i("Homie", "google " + lang() + " " + g + " -> " + said);
        } catch (Google.Away e) {
            android.util.Log.w("Homie", "google away: " + e.getMessage());
            line(e.getMessage() + " Using the offline one.", true);
            said = offlineGuess;
            if (said.isEmpty()) {
                AudioRecord m = Ears.mic();
                try { short[] pcm = ears.sentence(m, 7000, v -> show(x -> x.level(v))); state("Understanding"); said = pcm == null ? "" : ears.write(pcm); } finally { close(m); }
            }
        }
        show(v -> v.level(0));
        if (said.trim().isEmpty()) { line("I didn't hear anything.", true); rest(); } else command(said);
    }

    /** Checks the engines on this phone without touching the TV. */
    void selfTest(String text) {
        work.execute(() -> {
            try {
                File w = new File(ctx.getExternalFilesDir(null), "test.wav");
                if (w.exists()) { long t = SystemClock.elapsedRealtime(); String s = ears.hear(w); android.util.Log.i("Homie", "TEST heard ms " + (SystemClock.elapsedRealtime() - t) + " " + s); }
                for (String c : text.split("\\|")) { long t = SystemClock.elapsedRealtime(); android.util.Log.i("Homie", "TEST " + c + " => " + brain.think(Words.clean(c)) + " ms " + (SystemClock.elapsedRealtime() - t)); }
            } catch (Exception e) { android.util.Log.e("Homie", "TEST failed", e); }
        });
    }
}
