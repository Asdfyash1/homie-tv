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
    interface View { void state(String s); void tv(String s, boolean ok); void hearing(String s); void heard(String s); void line(String s, boolean bad); void level(float v); void ask(String q, java.util.function.Consumer<Boolean> done); }

    private static Homie me;
    static synchronized Homie get(Context c) { if (me == null) me = new Homie(c.getApplicationContext()); return me; }

    final Context ctx; final Tv tv; final Brain brain; final Smart smart; final Ears ears; final Pilot pilot; final Google google; final Remote remote = new Remote(); private final Wake wake;
    /** What was said and done, oldest first: {kind, text}. Kinds: me, ok, bad. */
    final LinkedList<String[]> story = new LinkedList<>();
    volatile String now = "Waking up", tvState = "Looking for the TV"; volatile boolean tvOk;
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextToSpeech voice; private boolean canSpeak;
    volatile View view; volatile boolean busy, handsFree; private volatile boolean tapped;
    private Thread listening;

    private Homie(Context c) {
        ctx = c; tv = new Tv(c); brain = new Brain(c); smart = new Smart(c); ears = new Ears(c); google = new Google(c); wake = new Wake(c); pilot = new Pilot(c, tv, this);
        voice = new TextToSpeech(c, s -> { canSpeak = s == TextToSpeech.SUCCESS;  });
        work.execute(() -> { try { state("Waking up"); brain.start(); state("Ready"); new Thread(smart::warm).start(); } catch (Exception e) { line(e.getMessage(), true); state("Not ready"); } });
    }

    private void show(java.util.function.Consumer<View> f) { ui.post(() -> { View v = view; if (v != null) f.accept(v); }); }
    void state(String s) { now = s; show(v -> v.state(s)); }
    void line(String s, boolean bad) { keep(bad ? "bad" : "ok", s); show(v -> v.line(s, bad)); }
    private void keep(String kind, String s) { synchronized (story) { story.add(new String[]{kind, s}); if (story.size() > 60) story.removeFirst(); } }

    /** Finds the TV and says so at the top of the screen. */
    void checkTv() {
        new Thread(() -> {
            try { tv.connect(); tvState = "TV connected"; tvOk = true; } catch (Exception e) { tvState = "TV not found"; tvOk = false; }
            show(v -> v.tv(tvState, tvOk));
        }).start();
    }
    @Override public void say(String s) { line(s, false); }
    private void speak(String s) { if (canSpeak) voice.setLanguage(new Locale(s.matches("(?s).*[\u0C00-\u0C7F].*") ? "te" : "en", "IN")); if (canSpeak) voice.speak(s, TextToSpeech.QUEUE_FLUSH, null, "h"); }

    @Override public boolean confirm(String q) {
        if (view == null) { line("Open the app to confirm: " + q, true); speak("Open the app to confirm."); return false; }
        CompletableFuture<Boolean> f = new CompletableFuture<>();
        speak(q); show(v -> v.ask(q, f::complete));
        try { return f.get(30, TimeUnit.SECONDS); } catch (Exception e) { return false; }
    }

    /** Runs a command in words. */
    void command(String said) { command(said, true); }

    /** sure: the user typed or tapped. After the wake word it may be the TV talking, so odd sentences do nothing. */
    void command(String said, boolean sure) {
        String c = Words.clean(said), w = Words.afterWake(said);
        String cmd = Words.corrected(w == null ? c : w);
        if (cmd.isEmpty()) return;
        keep("me", cmd); show(v -> v.heard(cmd));
        busy = true;
        work.execute(() -> {
            long t = SystemClock.elapsedRealtime();
            try {
                state("Thinking");
                boolean smarter = smart.here(), ponder = smarter && Words.ponder(cmd); pilot.any = Words.anything(cmd);
                List<JSONObject> steps = null;
                if (!ponder) try { steps = brain.think(cmd); } catch (JSONException e) { if (!smarter) throw new Pilot.Stuck("I didn't get that. Say it another way."); }
                boolean chat = steps != null && steps.isEmpty();
                if (smarter && !(chat && !sure) && (steps == null || chat || steps.get(0).optString("do").equals("ask"))) {
                    steps = ask(cmd);
                    if (steps.isEmpty()) return;
                }
                android.util.Log.i("Homie", "think ms " + (SystemClock.elapsedRealtime() - t) + " steps " + steps);
                if (steps.isEmpty()) { line("That didn't sound like a TV command.", true); return; }
                state("Working");
                try { pilot.run(steps); }
                catch (Pilot.Lost e) {
                    if (!smarter || pilot.stop) throw e;
                    line(e.getMessage() + " Trying another way.", true);
                    List<JSONObject> again = ask(cmd + ". That failed: " + e.getMessage());
                    if (again.isEmpty()) return;
                    pilot.run(again);
                }
                tvState = "TV connected"; tvOk = true; show(v -> v.tv(tvState, true));
                line("Done", false);
            } catch (Exception e) {
                String m = e.getMessage() == null ? "Something went wrong." : e.getMessage();
                android.util.Log.w("Homie", "failed " + m);
                line(m, true); speak(m);
            } finally { busy = false; state(handsFree ? "Say \"Hey Homie\"" : "Ready"); }
        });
    }

    /** Asks the smart model, says its answer and returns its steps. */
    private List<JSONObject> ask(String cmd) throws Exception {
        state("Thinking harder");
        long t = SystemClock.elapsedRealtime();
        String[] g = pilot.glance();
        Smart.Answer a;
        try { a = smart.think(g[0], g[1], cmd); } catch (JSONException e) { throw new Pilot.Stuck("I didn't get that. Say it another way."); }
        android.util.Log.i("Homie", "smart ms " + (SystemClock.elapsedRealtime() - t) + " app " + g[0] + " say " + a.say + " steps " + a.steps);
        if (!a.say.isEmpty()) { line(a.say, false); speak(a.say); }
        return a.steps;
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
        if (on) { if (listening == null || !listening.isAlive()) listen(); state("Say \"Hey Homie\""); } else { ears.run = false; new Thread(() -> remote.overhear(false)).start(); state("Ready"); }
    }

    private void rest() { state(handsFree ? "Say \"Hey Homie\"" : "Ready"); }

    private void listen() {
        ears.run = true;
        listening = new Thread(() -> {
            AudioRecord mic = null;
            try {
                do {
                    if (tapped) { mic = close(mic); tapped = false; ears.poke = false; hearCommand(true, true, true); continue; }
                    if (busy || canSpeak && voice.isSpeaking()) { mic = close(mic); Thread.sleep(150); continue; }
                    if (mic == null) mic = Ears.mic();
                    int where = wake.heard(mic, remote, ears, v -> show(x -> x.level(v)));
                    if (where == 0 || busy) continue;
                    android.util.Log.i("Homie", "wake word " + (where == 1 ? "here" : "other phone"));
                    mic = close(mic);
                    hearCommand(where == 2, false, true);
                } while (ears.run && handsFree || tapped);
            } catch (Exception e) { line(e.getMessage() == null ? "I can't use the microphone." : e.getMessage(), true); state("Ready"); }
            finally { close(mic); show(v -> v.level(0)); }
        }, "ears");
        listening.start();
    }

    private static AudioRecord close(AudioRecord m) { if (m != null) { try { m.stop(); } catch (IllegalStateException ignored) { } m.release(); } return null; }

    /** Google hears the command. Without Google, the small offline model does its best. */
    private void hearCommand(boolean nearOther, boolean sure, boolean again) throws Exception {
        state("Listening");
        String said;
        // Tapped while another phone controls this one: that phone's microphone is the one near the user.
        if (nearOther && remote.connected()) {
            try {
                List<String> g = remote.listen(lang(), w -> show(v -> v.hearing(w)), l -> show(v -> v.level(l)));
                said = Words.best(g);
                android.util.Log.i("Homie", "remote " + lang() + " " + g + " -> " + said);
                show(v -> v.level(0));
                done(said, nearOther, sure, again);
                return;
            } catch (Remote.Told e) { line(e.getMessage(), true); rest(); return; }
            catch (Remote.Gone e) { android.util.Log.w("Homie", "remote gone, using this phone's mic"); }
        }
        try {
            List<String> g = google.listen(lang(), w -> show(v -> v.hearing(w)), l -> show(v -> v.level(l)));
            said = Words.best(g);
            android.util.Log.i("Homie", "google " + lang() + " " + g + " -> " + said);
        } catch (Google.Away e) {
            android.util.Log.w("Homie", "google away: " + e.getMessage());
            line(e.getMessage() + " Using the offline one.", true);
            AudioRecord m = Ears.mic();
            try { short[] pcm = ears.sentence(m, 7000, v -> show(x -> x.level(v))); state("Understanding"); said = pcm == null ? "" : ears.write(pcm); } finally { close(m); }
        }
        show(v -> v.level(0));
        done(said, nearOther, sure, again);
    }

    private void done(String said, boolean nearOther, boolean sure, boolean again) throws Exception {
        if (said.trim().isEmpty()) { if (sure) line("I didn't hear anything.", true); rest(); }
        else if (again && "".equals(Words.afterWake(said))) hearCommand(nearOther, sure, false); // only "Hey Homie": now the command
        else command(said, sure);
    }

    /** Checks the engines on this phone without touching the TV. */
    void selfTest(String text) {
        work.execute(() -> {
            try {
                File w = new File(ctx.getExternalFilesDir(null), "test.wav");
                File hey = new File(ctx.getExternalFilesDir(null), "hey.wav"), pic = new File(ctx.getExternalFilesDir(null), "screen.png");
                if (hey.exists()) { long t = SystemClock.elapsedRealtime(); boolean h = wake.inWav(java.nio.file.Files.readAllBytes(hey.toPath())); android.util.Log.i("Homie", "TEST wake " + h + " ms " + (SystemClock.elapsedRealtime() - t)); }
                if (pic.exists()) {
                    long t = SystemClock.elapsedRealtime(); Screen s = new Eyes().read(java.nio.file.Files.readAllBytes(pic.toPath()));
                    android.util.Log.i("Homie", "TEST eyes ms " + (SystemClock.elapsedRealtime() - t) + " focus " + "box " + s.channelBox() + " " + (s.focus == null ? "none" : s.focus.l + "," + s.focus.t + "," + s.focus.r + "," + s.focus.b) + " | " + s.all.replace('\n', '|'));
                }
                if (w.exists()) { long t = SystemClock.elapsedRealtime(); String s = ears.hear(w); android.util.Log.i("Homie", "TEST heard ms " + (SystemClock.elapsedRealtime() - t) + " " + s); }
                if (text.startsWith("?")) { // the smart model alone; nothing reaches the TV
                    for (String c : text.substring(1).split("\\|")) { long t = SystemClock.elapsedRealtime(); Smart.Answer a = smart.think("home", "", Words.clean(c)); android.util.Log.i("Homie", "TEST smart " + c + " => " + a.say + " " + a.steps + " ms " + (SystemClock.elapsedRealtime() - t)); }
                    return;
                }
                for (String c : text.split("\\|")) { long t = SystemClock.elapsedRealtime(); android.util.Log.i("Homie", "TEST " + c + " => " + brain.think(Words.clean(c)) + " ms " + (SystemClock.elapsedRealtime() - t)); }
            } catch (Exception e) { android.util.Log.e("Homie", "TEST failed", e); }
        });
    }
}
