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

    final Context ctx; final Tv tv; final Brain brain; final Smart smart; final Ears ears; final Pilot pilot; final Google google; final Remote remote = new Remote(); final Bot bot; final Talk talk; private final Wake wake;
    /** What was said and done, oldest first: {kind, text}. Kinds: me, ok, bad. */
    final LinkedList<String[]> story = new LinkedList<>();
    volatile String now = "Waking up", tvState = "Looking for the TV"; volatile boolean tvOk;
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextToSpeech voice; private boolean canSpeak;
    volatile View view; volatile boolean busy, handsFree; private volatile boolean tapped;
    private Thread listening;

    private Homie(Context c) {
        ctx = c; tv = new Tv(c); brain = new Brain(c); smart = new Smart(c); ears = new Ears(c); google = new Google(c); wake = new Wake(c); pilot = new Pilot(c, tv, this); bot = new Bot(c, this); talk = new Talk(c);
        voice = new TextToSpeech(c, s -> { canSpeak = s == TextToSpeech.SUCCESS;  });
        if (brain.model().exists()) wakeUp(); else state("Homie needs its models");
    }

    private void wakeUp() { work.execute(() -> { try { state("Waking up"); brain.start(); rest(); new Thread(smart::warm).start(); } catch (Exception e) { line(e.getMessage(), true); state("Not ready"); } }); }

    volatile boolean fetching;

    /** Downloads what is missing, then starts. */
    void fetchModels() {
        if (fetching) return;
        fetching = true;
        new Thread(() -> {
            try { Models.fetch(ctx, this::state); fetching = false; line("Homie is ready.", false); wakeUp(); }
            catch (Exception e) { fetching = false; line(e.getMessage(), true); state("Homie needs its models"); }
        }).start();
    }

    private void show(java.util.function.Consumer<View> f) { ui.post(() -> { View v = view; if (v != null) f.accept(v); }); }
    void state(String s) { now = s; show(v -> v.state(s)); }
    /** While a command from Telegram runs: what to answer, and how to ask yes or no there. */
    private static final class Afar { String who; final List<String> said = new ArrayList<>(); java.util.function.Function<String, Boolean> ask; }
    private final ThreadLocal<Afar> afar = new ThreadLocal<>();

    /** Runs a command from Telegram. The phone stays silent; the answer goes back to the sender. */
    void fromAfar(long who, String said, java.util.function.Function<String, Boolean> ask, java.util.function.Consumer<String> answer) {
        String cmd = plain(said);
        if (cmd.isEmpty()) { answer.accept("What should I do?"); return; }
        if (!brain.model().exists()) { answer.accept("Homie's models aren't on the phone yet. Open the app there first."); return; }
        work.execute(() -> {
            Afar a = new Afar(); a.ask = ask; a.who = "" + who; afar.set(a);
            try {
                String did = act(cmd, true, false);
                if ("search".equals(did) || "open".equals(did)) a.said.add("What should I play?");
            } finally { afar.remove(); rest(); }
            answer.accept(a.said.isEmpty() ? "Done." : String.join("\n", a.said));
        });
    }

    /** What Homie answered to the message it is working on. */
    private final ThreadLocal<List<String>> turn = new ThreadLocal<>();

    void line(String s, boolean bad) { if (turn.get() != null) turn.get().add(s); Afar a = afar.get(); if (a != null) a.said.add((bad ? "\u26A0\uFE0F " : "") + s); keep(bad ? "bad" : "ok", s); show(v -> v.line(s, bad)); }
    private void keep(String kind, String s) { synchronized (story) { story.add(new String[]{kind, s}); if (story.size() > 60) story.removeFirst(); } }

    /** Finds the TV and says so at the top of the screen. */
    void checkTv() {
        new Thread(() -> {
            try { tv.connect(); tvState = "TV connected"; tvOk = true; } catch (Exception e) { tvState = "TV not found"; tvOk = false; }
            show(v -> v.tv(tvState, tvOk));
        }).start();
    }
    @Override public void say(String s) { if (!s.isEmpty()) line(s, false); }
    private void speak(String s) { speak(s, false); }
    private void speak(String s, boolean after) {
        if (!canSpeak || s.isEmpty() || afar.get() != null) return;
        voice.setLanguage(new Locale(s.matches("(?s).*[\u0C00-\u0C7F].*") ? "te" : "en", "IN"));
        voice.speak(s, after ? TextToSpeech.QUEUE_ADD : TextToSpeech.QUEUE_FLUSH, null, "h");
    }

    @Override public boolean confirm(String q) {
        if (afar.get() != null) return afar.get().ask.apply(q);
        if (view == null) { line("Open the app to confirm: " + q, true); speak("Open the app to confirm."); return false; }
        CompletableFuture<Boolean> f = new CompletableFuture<>();
        speak(q); show(v -> v.ask(q, f::complete));
        try { return f.get(30, TimeUnit.SECONDS); } catch (Exception e) { return false; }
    }

    /** Runs one typed or tapped command. */
    void command(String said) {
        String cmd = plain(said);
        if (cmd.isEmpty()) return;
        busy = true;
        work.execute(() -> { try { act(cmd, true, false); } finally { rest(); } });
    }

    /** The words of a command. A YouTube link becomes "link:" and the video, which speech can never produce. */
    private static String plain(String said) {
        String id = Tube.link(said); if (id != null) return "link:" + id;
        String w = Words.afterWake(said); return Words.corrected(w == null ? Words.clean(said) : w);
    }

    private static List<JSONObject> quick(String cmd) throws JSONException {
        if (cmd.startsWith("link:")) return new ArrayList<>(List.of(new JSONObject().put("do", "link").put("id", cmd.substring(5))));
        String[] q = Words.quick(cmd);
        if (q == null) return null;
        JSONObject o = new JSONObject().put("do", q[0]); int n = Integer.parseInt(q[2]);
        if (q[0].equals("press")) o.put("key", q[1]); else if (q[0].equals("move") || q[0].equals("volume")) o.put("dir", q[1]).put("by", n); else if (q[0].equals("select")) o.put("name", q[1]); else if (q[0].equals("pick")) o.put("n", n); else if (q[0].equals("skip")) o.put("ad", q[1].equals("ad"));
        return new ArrayList<>(List.of(o));
    }

    /**
     * Understands and does one command. sure: the user is surely talking to Homie; otherwise odd sentences (maybe the TV's own sound) do nothing.
     * Returns the last thing done ("play", "search", ...), "" when it only answered or failed, null when it wasn't meant for the TV.
     */
    private String act(String cmd, boolean sure, boolean inThisCall) {
        String seen = cmd.startsWith("link:") ? "Play this link" : cmd;
        keep("me", seen); show(v -> v.heard(seen));
        String who = afar.get() == null ? "here" : afar.get().who;
        if (cmd.matches("(please )?(forget|clear|delete|reset|wipe) (everything|(our |the |this |my )?(chat|memory|history|messages|conversation))( history| memory| please| now)?")) { talk.forget(who); line("I've forgotten our chat.", false); return ""; }
        busy = true;
        List<String[]> past = talk.past(who); List<JSONObject> done = new ArrayList<>(); boolean meant = true;
        turn.set(new ArrayList<>()); asked = null; answered = null; boolean fine = false;
        long t = SystemClock.elapsedRealtime();
        try {
            state("Thinking");
            boolean smarter = smart.here(), follow = smarter && !past.isEmpty() && Words.follow(cmd), ponder = smarter && (follow || Words.ponder(cmd) || Words.talk(cmd) || pilot.number(cmd) == null && !Words.order(cmd)); pilot.any = Words.anything(cmd);
            List<JSONObject> steps = quick(cmd);
            if (steps == null) {
                if (!ponder) try { steps = brain.think(cmd); } catch (JSONException e) { if (!smarter) throw new Pilot.Stuck("I didn't get that. Say it another way."); }
                if (smarter && steps != null && Words.wildGuess(cmd, names(steps))) { android.util.Log.i("Homie", "not pressing " + steps); steps = new ArrayList<>(); }
                boolean chat = steps != null && steps.isEmpty();
                if (smarter && !(chat && !sure) && (steps == null || chat || steps.get(0).optString("do").equals("ask"))) {
                    steps = ask(cmd, past);
                    if (steps.isEmpty()) return "";
                }
            }
            android.util.Log.i("Homie", "think ms " + (SystemClock.elapsedRealtime() - t) + " steps " + steps);
            if (steps.isEmpty()) { meant = false; line("That didn't sound like a TV command.", true); return null; }
            done = steps;
            if (inThisCall && !inCall) return "";
            state("Working");
            try { pilot.run(steps); }
            catch (Pilot.Lost e) {
                if (!smarter || pilot.stop) throw e;
                line(e.getMessage() + " Trying another way.", true);
                List<JSONObject> again = ask(cmd + ". That failed: " + e.getMessage(), past);
                if (again.isEmpty() || inThisCall && !inCall) return "";
                pilot.run(again); steps = again; done = again;
            }
            tvState = "TV connected"; tvOk = true; show(v -> v.tv(tvState, true));
            if (!inThisCall && !pilot.stop) pilot.check(steps); // in a call the next sentence is already coming
            fine = true; return steps.get(steps.size() - 1).optString("do");
        } catch (Exception e) {
            String m = e.getMessage() == null ? "Something went wrong." : e.getMessage();
            android.util.Log.w("Homie", "failed " + m);
            line(m, true); if (!inThisCall || inCall) speak(m);
            return "";
        } finally { busy = false; if (meant) talk.add(who, asked == null ? seen : asked, answered != null && (fine || done.isEmpty()) ? answered : Talk.answer(String.join(". ", turn.get()), done)); turn.remove(); }
    }

    // ---- a call: say it once, then just keep talking

    volatile boolean inCall;

    void hangUp() { inCall = false; pilot.stop = true; if (canSpeak) voice.stop(); if (remote.listening()) remote.finish(); if (google.listening()) google.finish(); rest(); }

    private void call(boolean nearOther, boolean tappedMic) throws Exception {
        inCall = true;
        boolean sure = tappedMic, playing = false; int quiet = 0;
        try {
            while (inCall) {
                Thread.sleep(canSpeak ? 200 : 0);
                for (int i = 0; i < 150 && inCall && canSpeak && voice.isSpeaking(); i++) Thread.sleep(100); // don't listen to our own voice
                if (!inCall) return;
                String said = hear(nearOther);
                if (!inCall || said == null) return;
                if (said.trim().isEmpty()) { if (playing || !sure || ++quiet > 1) return; continue; }
                quiet = 0;
                String cmd = plain(said);
                if (cmd.isEmpty()) { sure = true; speak("Yes?"); continue; } // only "Hey Homie"
                if (Words.bye(cmd)) { keep("me", cmd); show(v -> v.heard(cmd)); speak("Bye."); return; }
                if (Words.nod(cmd)) { if (playing) return; continue; }
                boolean s = sure && !playing;
                String did = work.submit(() -> act(cmd, s, true)).get();
                if (did == null) return; // probably the TV talking
                sure = true;
                playing = List.of("play", "channel", "another", "pick").contains(did); // from now on the microphone also hears the film
                if (did.equals("search")) { line("What should I play?", false); speak("What should I play?", true); }
                else if (did.equals("open")) { line("It's open. What next?", false); speak("What next?", true); }
            }
        } finally { inCall = false; show(v -> v.level(0)); rest(); }
    }

    /** The last message as the smart model read it. */
    private String asked, answered;

    private static List<String> names(List<JSONObject> steps) { List<String> l = new ArrayList<>(); for (JSONObject s : steps) l.add(s.optString("do")); return l; }

    /** Asks the smart model, says its answer and returns its steps. */
    private List<JSONObject> ask(String cmd, List<String[]> past) throws Exception {
        state("Thinking harder");
        long t = SystemClock.elapsedRealtime();
        boolean hello = Words.greeting(cmd), trouble = Words.trouble(cmd);
        String[] g = hello ? new String[]{"tv", ""} : pilot.glance(Words.talk(cmd), trouble);
        Smart.Answer a;
        try { a = smart.think(g[0], g[1], cmd, past, hello); if (g[1].isEmpty()) asked = a.line; answered = a.raw; } catch (JSONException e) { throw new Pilot.Stuck("I didn't get that. Say it another way."); }
        android.util.Log.i("Homie", "smart ms " + (SystemClock.elapsedRealtime() - t) + " app " + g[0] + (g[1].isEmpty() ? "" : " screen") + " need " + a.need + " say " + a.say + " steps " + a.steps);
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
                    if (tapped) { mic = close(mic); tapped = false; ears.poke = false; call(true, true); continue; }
                    if (busy || canSpeak && voice.isSpeaking()) { mic = close(mic); Thread.sleep(150); continue; }
                    if (mic == null) mic = Ears.mic();
                    int where = wake.heard(mic, remote, ears, v -> show(x -> x.level(v)));
                    if (where == 0 || busy) continue;
                    android.util.Log.i("Homie", "wake word " + (where == 1 ? "here" : "other phone"));
                    mic = close(mic);
                    call(where == 2, false);
                } while (ears.run && handsFree || tapped);
            } catch (Exception e) { line(e.getMessage() == null ? "I can't use the microphone." : e.getMessage(), true); state("Ready"); }
            finally { close(mic); show(v -> v.level(0)); }
        }, "ears");
        listening.start();
    }

    private static AudioRecord close(AudioRecord m) { if (m != null) { try { m.stop(); } catch (IllegalStateException ignored) { } m.release(); } return null; }

    /** One sentence, "" when nobody spoke, null when listening is impossible. Without Google, the small offline model does its best. */
    private String hear(boolean nearOther) throws Exception {
        state("Listening");
        // While another phone controls this one, that phone's microphone is the one near the user.
        if (nearOther && remote.connected()) {
            try {
                List<String> g = remote.listen(lang(), w -> show(v -> v.hearing(w)), l -> show(v -> v.level(l)));
                android.util.Log.i("Homie", "remote " + lang() + " " + g);
                return Words.best(g);
            } catch (Remote.Told e) { line(e.getMessage(), true); return null; }
            catch (Remote.Gone e) { android.util.Log.w("Homie", "remote gone, using this phone's mic"); }
        }
        if (!inCall) return null;
        try {
            List<String> g = google.listen(lang(), w -> show(v -> v.hearing(w)), l -> show(v -> v.level(l)));
            android.util.Log.i("Homie", "google " + lang() + " " + g);
            return Words.best(g);
        } catch (Google.Away e) {
            android.util.Log.w("Homie", "google away: " + e.getMessage());
            line(e.getMessage() + " Using the offline one.", true);
            AudioRecord m = Ears.mic();
            try { short[] pcm = ears.sentence(m, 7000, v -> show(x -> x.level(v))); state("Understanding"); return pcm == null ? "" : ears.write(pcm); } finally { close(m); }
        }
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
                    android.util.Log.i("Homie", "TEST eyes ms " + (SystemClock.elapsedRealtime() - t) + " skip " + (s.skip() == null ? "none" : s.skip().label + (s.skip().lit ? " selected" : " not selected")) + " focus " + "box " + s.channelBox() + " " + (s.focus == null ? "none" : s.focus.l + "," + s.focus.t + "," + s.focus.r + "," + s.focus.b) + " | " + s.all.replace('\n', '|'));
                }
                if (w.exists()) { long t = SystemClock.elapsedRealtime(); String s = ears.hear(w); android.util.Log.i("Homie", "TEST heard ms " + (SystemClock.elapsedRealtime() - t) + " " + s); }
                if (text.startsWith("?")) { // the smart model alone; nothing reaches the TV
                    List<String[]> past = new ArrayList<>(); // as one conversation
                    for (String c : text.substring(1).split("\\|")) { long t = SystemClock.elapsedRealtime(); String[] y = c.split("@", 2); String cc = Words.clean(y[0]); Smart.Answer a = smart.think("jiotv", y.length > 1 ? y[1].replace(';', '|') : "", cc, past, Words.greeting(cc)); past.add(new String[]{a.line, a.raw}); past = Talk.trim(past); android.util.Log.i("Homie", "TEST smart " + c + (Words.order(cc) ? " (order)" : "") + " => " + a.need + " " + a.say + " " + a.steps + " ms " + (SystemClock.elapsedRealtime() - t)); }
                    return;
                }
                for (String c : text.split("\\|")) { long t = SystemClock.elapsedRealtime(); android.util.Log.i("Homie", "TEST " + c + " => " + brain.think(Words.clean(c)) + " ms " + (SystemClock.elapsedRealtime() - t)); }
            } catch (Exception e) { android.util.Log.e("Homie", "TEST failed", e); }
        });
    }
}
