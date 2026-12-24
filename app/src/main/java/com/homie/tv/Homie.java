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

    final Context ctx; final Tv tv; final Brain brain; final Ears ears; final Pilot pilot;
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextToSpeech voice; private boolean canSpeak;
    volatile View view; volatile boolean busy, handsFree; private volatile long awakeUntil;
    private Thread listening;

    private Homie(Context c) {
        ctx = c; tv = new Tv(c); brain = new Brain(c); ears = new Ears(c); pilot = new Pilot(c, tv, this);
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

    /** One tap on the mic: the next sentence is a command. */
    void tapToTalk() {
        awakeUntil = SystemClock.elapsedRealtime() + 9000;
        if (listening == null || !listening.isAlive()) listen(false);
        state("Listening");
    }

    void setHandsFree(boolean on) {
        handsFree = on;
        if (on) { if (listening == null || !listening.isAlive()) listen(true); state("Say \"Hey Homie\""); } else { ears.run = false; state("Ready"); }
    }

    private void listen(boolean loop) {
        ears.run = true;
        listening = new Thread(() -> {
            AudioRecord mic = null;
            try {
                mic = Ears.mic();
                do {
                    short[] pcm = ears.sentence(mic, handsFree ? 0 : 7000, v -> show(x -> x.level(v)));
                    if (pcm == null) { if (!handsFree) { state("Ready"); break; } continue; }
                    if (busy || canSpeak && voice.isSpeaking()) continue;
                    boolean awake = SystemClock.elapsedRealtime() < awakeUntil + pcm.length / 16;
                    if (!handsFree) state("Understanding");
                    String s = ears.write(pcm), after = s.isEmpty() ? null : Words.afterWake(s);
                    if (after != null && after.isEmpty()) { awakeUntil = SystemClock.elapsedRealtime() + 7000; state("Listening"); speak("Yes?"); continue; }
                    if (after != null || awake && !s.isEmpty()) { awakeUntil = 0; command(s); }
                    else if (!handsFree) { line("I didn't hear anything.", true); state("Ready"); }
                } while (ears.run && handsFree);
            } catch (Exception e) { line(e.getMessage(), true); state("Ready"); }
            finally { if (mic != null) { mic.stop(); mic.release(); } show(v -> v.level(0)); }
        }, "ears");
        listening.start();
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
