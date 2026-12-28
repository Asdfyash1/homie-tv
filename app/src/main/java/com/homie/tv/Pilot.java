package com.homie.tv;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.URLEncoder;
import java.util.*;
import org.json.JSONObject;

/** Carries out the steps on the TV: looks at the screen, acts, looks again. */
final class Pilot {
    interface Host { void say(String s); boolean confirm(String q); }
    static class Stuck extends Exception { Stuck(String m) { super(m); } }
    /** Stuck because of what is on the screen; worth another idea. */
    static final class Lost extends Stuck { Lost(String m) { super(m); } }

    private static final String JIO = "com.jio.media.jiotvplus";
    private static final Map<String, String> APPS = new LinkedHashMap<>();
    static {
        String[] a = {"jiotv", JIO, "netflix", "com.netflix.ninja", "youtube", "com.google.android.youtube.tv", "hotstar", "in.startv.hotstar",
                "prime", "com.amazon.amazonvideo.livingroom", "sun nxt", "com.suntv.sunnxt", "sony liv", "com.sonyliv", "zee five", "com.graymatrix.did",
                "aha", "ahaflix.tv", "mx player", "com.mxtech.videoplayer.television", "spotify", "com.spotify.tv.android", "play store", "com.android.vending", "vlc", "org.videolan.vlc"};
        for (int i = 0; i < a.length; i += 2) APPS.put(a[i], a[i + 1]);
    }
    static final String CHANNELS = "disney=658\nzee telugu=1404\nzee telugu hd=1403\ngemini tv=1405";

    private final Tv tv; private final Eyes eyes = new Eyes(); private final Host host; private final SharedPreferences prefs;
    volatile boolean stop, any; // any: they left the choice to Homie

    private final java.io.File last; // the latest picture read, to see what went wrong

    Pilot(Context c, Tv t, Host h) { last = new java.io.File(c.getExternalFilesDir(null), "last.png"); tv = t; host = h; prefs = c.getSharedPreferences("s", 0); }

    void run(List<JSONObject> steps) throws Exception {
        stop = false;
        tv.connect();
        for (JSONObject s : steps) {
            if (stop) throw new Stuck("Stopped.");
            host.say(words(s));
            step(s);
        }
    }

    static String words(JSONObject s) {
        switch (s.optString("do")) {
            case "open": return "Open " + s.optString("app");
            case "channel": return "Channel " + (s.has("number") ? s.optInt("number") : s.optString("name"));
            case "play": return "Play " + s.optString("title");
            case "search": return "Search " + s.optString("text");
            case "pick": return s.optInt("n") < 0 ? "Pick the last one" : "Pick number " + s.optInt("n");
            case "volume": return "Volume " + s.optString("dir") + " " + s.optInt("by", 3);
            case "move": return "Move " + s.optString("dir") + " " + s.optInt("by", 1);
            case "press": return Map.of("chup", "Next channel", "chdown", "Previous channel", "forward", "Skip forward", "rewind", "Skip back").getOrDefault(s.optString("key"), "Press " + s.optString("key"));
            case "select": return "Select " + s.optString("name");
            case "another": return "Another one";
            case "skip": return "Skip";
            case "link": return "Open the link";
            case "find": return "Look for " + s.optString("name");
            case "type": return "Type " + s.optString("text");
            case "mute": return "Mute";
            case "unmute": return "Unmute";
            case "off": return "Turn the TV off";
            default: return "Which one do you mean?";
        }
    }

    private void step(JSONObject s) throws Exception {
        switch (s.getString("do")) {
            case "open": open(s.getString("app")); break;
            case "channel": channel(s); break;
            case "play": play(s.getString("title")); break;
            case "search": search(s.getString("text"), false); break;
            case "pick": pick(s.getInt("n")); break;
            case "volume": volume(s.getString("dir"), s.optInt("by", 3)); break;
            case "mute": mute(true); break;
            case "unmute": mute(false); break;
            case "off": if (host.confirm("Turn the TV off?")) keys(223, 1); else throw new Stuck("Okay, I left the TV on."); break;
            case "move": slowly(Map.of("up", 19, "down", 20, "left", 21, "right", 22).get(s.getString("dir")), s.optInt("by", 1)); break;
            case "press": press(s.getString("key")); break;
            case "select": if (Words.key(s.getString("name")).matches("skip( the)?( ads?)?( button)?")) skip(true); else select(s.getString("name")); break;
            case "another": another(); break;
            case "link": link(s.getString("id")); break;
            case "skip": skip(s.optBoolean("ad")); break;
            case "find": find(s.getString("name")); break;
            case "type": type(s.getString("text")); break;
            default: throw new Stuck("Which one do you mean?");
        }
    }

    // ---- helpers

    void keys(int code, int times) throws Exception { int[] c = new int[times]; Arrays.fill(c, code); tv.keys(80, c); }

    /** With a small gap, so the TV counts every press of a repeated key. */
    private void slowly(int code, int times) throws Exception { int[] c = new int[times]; Arrays.fill(c, code); tv.keys(250, c); }

    private void press(String k) throws Exception {
        if (k.equals("ok")) { Screen s = look(); guard(s, s.focus == null ? "" : s.focus.label); }
        keys(Map.of("ok", 23, "back", 4, "home", 3, "play", 126, "pause", 127, "chup", 166, "chdown", 167, "forward", 90, "rewind", 89).get(k), 1);
    }

    /** What is on the TV now. An app that hides its screen gives an empty one marked hidden. */
    Screen look() throws Exception {
        try { return watchScreen(); } catch (Tv.Hidden e) { Screen s = new Screen(); s.hidden = true; return s; }
    }

    private static String name(String pkg) { for (Map.Entry<String, String> e : APPS.entrySet()) if (e.getValue().equals(pkg)) return Character.toUpperCase(e.getKey().charAt(0)) + e.getKey().substring(1); return "This app"; }
    private String blind() throws Exception { return name(front()) + " doesn't let me see its screen. Guide me: up, down, left, right, OK or back."; }

    /** Looks at the TV after doing something: says what is selected now, and presses Retry once when a channel or app shows an error. */
    void check(List<JSONObject> steps) {
        try {
            String d = steps.get(steps.size() - 1).optString("do");
            if (!List.of("open", "channel", "play", "select", "pick", "move", "press", "find", "type").contains(d)) return;
            boolean starts = List.of("open", "channel", "play", "select", "pick").contains(d);
            pause(starts ? 2500 : 500);
            Screen s = look();
            if (s.hidden) { host.say(d.equals("play") || d.equals("channel") ? "" : "Done. " + blind()); return; }
            if (!s.seen && s.retry() != null && Words.error(s.all)) {
                host.say("The TV shows an error, so I'm pressing " + s.retry().label + ".");
                choose(s, s.retry()); pause(4000); s = look();
                host.say(s.retry() != null ? "It still shows the error. The channel or the internet may be down." : "The error is gone now.");
                return;
            }
            if (d.equals("channel") || d.equals("play")) return;
            String on = s.on();
            if (!on.isEmpty()) host.say("Now on: " + on);
        } catch (Exception e) { android.util.Log.w("Homie", "looking afterwards: " + e.getMessage()); }
    }

    private Screen watchScreen() throws Exception {
        String f = front();
        // These draw their own screen and describe nothing, so look at the picture.
        if (f.equals(APPS.get("youtube")) || f.equals(APPS.get("netflix"))) { byte[] p = tv.picture(); try (java.io.OutputStream o = new java.io.FileOutputStream(last)) { o.write(p); } catch (java.io.IOException ignored) { } return eyes.read(p); }
        for (int i = 0; ; i++) {
            String x = tv.sh("rm -f /data/local/tmp/homie.xml; uiautomator dump /data/local/tmp/homie.xml >/dev/null 2>&1; cat /data/local/tmp/homie.xml 2>/dev/null; rm -f /data/local/tmp/homie.xml", 25);
            if (x.contains("</hierarchy>") || i == 1) {
                Screen s = Screen.parse(x);
                for (Screen.Item n : s.items) if (!n.label.isEmpty()) return s;
                return eyes.read(tv.picture());
            }
            Thread.sleep(1200);
        }
    }

    /** What the smart model gets to know about the TV: {app, words on the screen}. */
    String[] glance(boolean talk, boolean trouble) {
        String app = "unknown", seen = "";
        try {
            String f = front(); app = f.contains("launcher") || f.contains("home") ? "home" : f;
            for (Map.Entry<String, String> e : APPS.entrySet()) if (e.getValue().equals(f)) app = e.getKey();
            if (trouble || !talk && !f.equals(JIO)) {
                Set<String> l = new LinkedHashSet<>();
                for (Screen.Item i : look().items) if (i.label.length() > 2 && i.label.length() < 70) l.add(i.label);
                StringBuilder b = new StringBuilder();
                for (String x : l) { if (b.length() + x.length() > 600) break; b.append(b.length() == 0 ? "" : " | ").append(x); }
                seen = f.equals(JIO) && !Words.error(b.toString()) ? "" : b.toString(); // live TV shows no list, only errors matter
            }
        } catch (Exception ignored) { }
        return new String[]{app, seen};
    }

    private String front() throws Exception {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([\\w.]+)/[\\w.$]+\\}").matcher(tv.sh("dumpsys window | grep -m1 mCurrentFocus"));
        return m.find() ? m.group(1) : "";
    }

    private void pause(int ms) throws Exception { for (int i = 0; i < ms && !stop; i += 100) Thread.sleep(100); if (stop) throw new Stuck("Stopped."); }

    /** Asks first before anything that signs in, costs money or removes things. */
    private void guard(Screen s, String label) throws Exception {
        if ((Screen.risky(label) || s.signIn()) && !host.confirm("Press \"" + (label.isEmpty() ? "OK" : label) + "\" on the TV? It may sign in, cost money or change something."))
            throw new Stuck("Okay, I didn't press it.");
    }

    private static String safe(String s) { return s.replaceAll("[^\\p{L}\\p{M}\\p{N} \\-]", " ").trim().replaceAll("\\s+", " "); }

    // ---- apps and channels

    private void open(String name) throws Exception {
        String n = Words.key(name);
        if (n.equals("settings")) { tv.sh("am start -a android.settings.SETTINGS"); pause(1500); return; }
        String all = tv.sh("pm list packages"), pkg = APPS.get(n);
        if (pkg != null && !all.contains("package:" + pkg)) pkg = null;
        if (pkg == null) {
            String q = n.replace(" ", "");
            if (q.length() > 3) for (String l : all.split("\\s+")) if (l.replace(".", "").replace("_", "").toLowerCase(Locale.ROOT).contains(q)) { pkg = l.substring(8); break; }
        }
        if (pkg == null && number(n) != null) { digits(number(n)); return; }
        if (pkg == null) { keys(3, 1); pause(2500); select(name); return; }
        launch(pkg);
    }

    private void launch(String pkg) throws Exception {
        if (!pkg.matches("[A-Za-z0-9_.]+")) throw new Stuck("I can't open that app.");
        if (front().equals(pkg)) return;
        tv.sh("monkey -p " + pkg + " -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1 || monkey -p " + pkg + " -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1", 25);
        for (int i = 0; i < 12; i++) { pause(700); if (front().equals(pkg)) { pause(pkg.equals(JIO) ? 12000 : 5000); return; } }
        throw new Lost("That app didn't open.");
    }

    Integer number(String name) {
        String q = Words.key(name).replaceAll(" (channel|tv)$", ""); Integer loose = null;
        for (String l : prefs.getString("channels", CHANNELS).split("\n")) {
            String[] p = l.split("=");
            if (p.length != 2 || !p[1].trim().matches("\\d{1,4}")) continue;
            String k = Words.key(p[0]); int v = Integer.parseInt(p[1].trim());
            if (k.replace(" ", "").equals(Words.key(name).replace(" ", ""))) return v;
            if (loose == null && k.replaceAll(" (channel|tv)$", "").equals(q)) loose = v;
        }
        return loose;
    }

    /** JioTV shows the name of a channel when it opens, and of the ones beside it. Homie keeps them, so next time the name is enough. */
    private void learn(int n) {
        try {
            if (!front().equals(JIO)) return;
            String list = prefs.getString("channels", CHANNELS);
            if (list.matches("(?s).*=\\s*" + n + "\\s*(\n.*)?")) return;
            Map<Integer, String> names = new TreeMap<>();
            for (int i = 0; i < 4 && !names.containsKey(n) && !stop; i++) { Thread.sleep(700); names = eyes.read(tv.picture()).channels(n); }
            String now = withNames(list, names);
            if (!now.equals(list)) { prefs.edit().putString("channels", now).apply(); android.util.Log.i("Homie", "learned channels " + names); }
        } catch (Exception e) { android.util.Log.w("Homie", "learning channels: " + e.getMessage()); }
    }

    /** Adds new names to the list; what the user wrote stays as it is. */
    static String withNames(String list, Map<Integer, String> names) {
        Set<String> have = new HashSet<>(); for (String l : list.split("\n")) for (String x : l.split("=")) have.add(Words.key(x));
        StringBuilder b = new StringBuilder(list.trim());
        for (Map.Entry<Integer, String> e : names.entrySet()) { String k = Words.key(e.getValue()); if (!k.isEmpty() && !have.contains(k) && !have.contains("" + e.getKey())) b.append(b.length() == 0 ? "" : "\n").append(k).append('=').append(e.getKey()); }
        return b.toString();
    }

    private void channel(JSONObject s) throws Exception {
        Integer n = s.has("number") ? Integer.valueOf(s.getInt("number")) : number(s.getString("name"));
        if (n == null) throw new Lost("I don't know the number for " + s.getString("name") + ". Add it in Settings, or say the number.");
        digits(n);
    }

    private void digits(int n) throws Exception {
        String f = front();
        if (!f.equals(JIO) && !f.contains("ottnavigator")) launch(JIO);
        int[] codes = String.valueOf(n).chars().map(c -> 7 + c - '0').toArray();
        for (int i = 0; i < 3; i++) {
            tv.keys(220, codes);
            pause(300);
            Screen s = eyes.read(tv.picture());
            String box = s.channelBox();
            boolean none = Words.key(s.all).contains("no channels found");
            if (box == null || box.equals("" + n) && !none) { learn(n); return; }
            // A number stays in JioTV's box until it is erased: Back takes away one digit.
            slowly(4, box.length()); pause(400);
            if (box.equals("" + n)) throw new Stuck("There is no channel " + n + ".");
        }
        throw new Stuck("The TV didn't take the number " + n + ".");
    }

    /** The TV's volume now, or -1. Each press of the volume key changes it by one. */
    private int level() throws Exception { return level(tv.sh("dumpsys audio | grep -A6 'STREAM_MUSIC:' | head -7")); }
    static int level(String audio) {
        java.util.regex.Matcher d = java.util.regex.Pattern.compile("Devices: (\\w+)").matcher(audio);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\(" + (d.find() ? d.group(1) : "speaker") + "\\): (\\d+)").matcher(audio);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private void volume(String dir, int by) throws Exception {
        if (dir.equals("to")) {
            int now = level(); if (now < 0) throw new Stuck("I can't read the TV's volume. Say up or down.");
            if (now == by) { host.say("Volume is already " + now + "."); return; }
            dir = by > now ? "up" : "down"; by = Math.abs(by - now);
        }
        keys(dir.equals("up") ? 24 : 25, by); pause(300);
        int now = level(); if (now >= 0) host.say("Volume is now " + now + ".");
    }

    private void mute(boolean want) throws Exception {
        String a = tv.sh("dumpsys audio | grep -A3 'STREAM_MUSIC:' | grep -m1 -i 'muted'");
        if (!a.toLowerCase(Locale.ROOT).contains(want ? "true" : "false")) keys(164, 1);
    }

    // ---- finding and choosing things

    /** "Play Zee Telugu" means the channel, unless a video app is open. */
    private void play(String title) throws Exception {
        String f = front(); Integer n = number(title);
        if (n != null && !f.equals(APPS.get("youtube")) && !f.equals(APPS.get("netflix"))) digits(n);
        else if (!f.equals(APPS.get("youtube")) || !watch(title)) search(title, true);
    }

    private void link(String id) throws Exception {
        if (!id.matches("[A-Za-z0-9_-]{11}")) throw new Stuck("I can't open that link.");
        Tube.Video v = new Tube.Video(); v.id = id; v.title = Tube.title(id); found = new ArrayList<>(); start(v);
    }

    private List<Tube.Video> found = new ArrayList<>();

    /** Presses an advert's Skip button: goes to it, checks that it is the selected one, then OK. ad: they said it is an advert; otherwise skip forward when there is none. */
    private void skip(boolean ad) throws Exception {
        if (!front().equals(APPS.get("youtube"))) { if (ad) select("skip"); else keys(90, 1); return; }
        boolean pressed = false; int gone = 0;
        for (int n = 0; n < 14; n++) {
            Screen s = look(); Screen.Item b = s.skip();
            if (b == null) {
                boolean advert = Words.key(s.all).contains("sponsored");
                if (pressed && !advert) return;
                if (!advert && ++gone > 1) { if (ad) throw new Stuck("I don't see a Skip button now."); keys(90, 1); return; }
                pause(700); continue; // the button may still be coming
            }
            gone = 0;
            if (b.lit) { keys(23, 1); pressed = true; pause(1200); } else { keys(22, 1); pause(400); } // Skip is the last button on the right
        }
        throw new Stuck("YouTube isn't letting me skip this one yet.");
    }

    private void another() throws Exception {
        if (found.isEmpty() || !front().equals(APPS.get("youtube"))) throw new Stuck("Another what? Tell me a name.");
        start(found.remove(0));
    }

    private void start(Tube.Video v) throws Exception {
        host.say(v.title);
        tv.sh("am start -a android.intent.action.VIEW -d 'https://www.youtube.com/watch?v=" + v.id + "' " + APPS.get("youtube"));
    }

    /** Opens the right video itself, so an advert in the results can't be picked. False: YouTube couldn't be asked. */
    private boolean watch(String title) throws Exception {
        Tube.Video v;
        title = title.replaceAll("(?i)^(some|any|a) ", "");
        List<Tube.Video> l;
        try { l = Tube.search(title); v = Tube.best(l, title, any); } catch (Exception e) { android.util.Log.w("Homie", "youtube: " + e); return false; }
        if (v == null) return false;
        if (stop) throw new Stuck("Stopped.");
        android.util.Log.i("Homie", "youtube " + title + " -> " + v.id + " " + v.title);
        l.remove(v); found = l; start(v);
        return true;
    }

    private void search(String what, boolean play) throws Exception {
        String q = safe(what), f = front(), u = URLEncoder.encode(q, "UTF-8");
        if (q.isEmpty()) throw new Stuck("What should I search for?");
        if (f.equals(APPS.get("youtube"))) tv.sh("am start -a android.intent.action.VIEW -d 'https://www.youtube.com/results?search_query=" + u + "' " + f);
        else if (f.equals(APPS.get("netflix"))) tv.sh("am start -a android.intent.action.VIEW -d 'https://www.netflix.com/search?q=" + u + "' " + f);
        else tv.sh("am start -a android.search.action.GLOBAL_SEARCH --es query '" + q + "'");
        pause(5000);
        if (!play) return;
        Screen s = look();
        if (s.hidden) { host.say("I searched for " + q + ". " + blind()); return; }
        s.items.removeIf(x -> x.label.matches("(?is).*\\b(sponsored|advertisement)\\b.*"));
        if (s.seen) s.items.removeIf(x -> x.b < s.h / 5); // the search box repeats what was typed
        Screen.Item i = s.find(q);
        if (i == null) throw new Lost("I searched for " + q + ". Tell me which one to play.");
        choose(s, i);
    }

    private void select(String name) throws Exception {
        Screen s = look(); Screen.Item i = s.find(name);
        if (s.hidden) throw new Stuck(blind());
        if (Words.key(name).matches("retry|try again|reload|refresh")) { if (s.retry() == null) throw new Lost("I don't see a Retry button now."); choose(s, s.retry()); return; }
        for (int n = 0; i == null && n < 3 && !s.items.isEmpty(); n++) { keys(20, 1); pause(500); s = look(); i = s.find(name); }
        if (i == null) throw new Lost(s.items.isEmpty() ? "I can't read this screen. Use move and OK." : "I can't see " + name + " on the screen.");
        choose(s, i);
    }

    private void find(String name) throws Exception {
        String before = "";
        for (int n = 0; n < 12; n++) {
            Screen s = look();
            if (s.hidden) throw new Stuck(blind());
            if (s.find(name) != null) return;
            if (s.items.isEmpty()) throw new Stuck("I can't read this screen. Say move down instead.");
            String now = s.all + (s.focus == null ? "" : s.focus.t);
            if (now.equals(before)) break;
            before = now; keys(20, 2); pause(500);
        }
        throw new Lost("I couldn't find " + name + ".");
    }

    private void pick(int n) throws Exception {
        Screen s = look(); if (s.hidden) throw new Stuck(blind()); Screen.Item i = s.seen ? null : s.nth(n);
        if (i != null) { choose(s, i); return; }
        if (!s.seen && !s.items.isEmpty() || n < 0) throw new Lost("I can't tell which one that is. Say its name.");
        // Screens read from a picture: count from the item that is selected now.
        if (s.seen && (s.focus == null || s.focus.b < s.h / 5)) { keys(20, 1); pause(700); s = look(); }
        int left = s.focus == null ? 0 : Math.max(0, (int) ((s.focus.l - s.h * .15) / Math.max(1, s.focus.r - s.focus.l))), go = n - 1 - left; // things to the left of the selected one
        if (go != 0) slowly(go > 0 ? 22 : 21, Math.abs(go));
        pause(400); guard(s, ""); keys(23, 1);
    }

    private void choose(Screen s, Screen.Item i) throws Exception {
        guard(s, i.label);
        if (s.seen) { walk(s, i); return; }
        tv.sh("input tap " + i.x() + " " + i.y());
        pause(1500);
        Screen now = look();
        if (!now.all.equals(s.all)) return;
        // The tap did nothing: walk there with the arrows.
        int same = 0;
        for (int n = 0; n < 14; n++) {
            Screen.Item f = now.focus;
            if (f == null) throw new Stuck("I can't tell what is selected. Use move and OK.");
            int dx = i.x() - f.x(), dy = i.y() - f.y();
            boolean on = f.l <= i.x() && f.r >= i.x() && f.t <= i.y() && f.b >= i.y();
            if (on) { keys(23, 1); return; }
            boolean vertical = Math.abs(dy) > (f.b - f.t) / 2;
            keys(vertical ? (dy > 0 ? 20 : 19) : (dx > 0 ? 22 : 21), 1);
            pause(300);
            now = look();
            same = now.focus != null && now.focus.l == f.l && now.focus.t == f.t ? same + 1 : 0;
            if (same > 1) break;
            Screen.Item moved = now.find(i.label);
            if (moved != null) i = moved;
        }
        throw new Lost("I couldn't reach " + i.label + ".");
    }

    /** Goes to something seen in the picture with the arrow keys, looking again after every move. */
    private void walk(Screen s, Screen.Item i) throws Exception {
        String name = i.label, was = "";
        for (int n = 0, stuck = 0; n < 16; n++) {
            Screen.Item f = s.focus;
            if (f == null) throw new Stuck("I can see " + name + ", but not what is selected. Say move and OK.");
            int under = s.h / 6; // titles sit just below their picture
            boolean row = i.y() >= f.t - 12 && i.y() <= f.b + under, col = i.x() >= f.l - 12 && i.x() <= f.r + 12;
            if (row && col) { keys(23, 1); return; }
            if (row) slowly(i.x() > f.x() ? 22 : 21, Math.max(1, Math.min(4, Math.round(Math.abs(i.x() - f.x()) / (float) (f.r - f.l + 20)))));
            else keys(i.y() > f.y() ? 20 : 19, 1);
            pause(700);
            s = look();
            Screen.Item again = s.find(name); String now = s.all + (s.focus == null ? "" : s.focus.l + "," + s.focus.t);
            stuck = again == null || now.equals(was) ? stuck + 1 : 0; was = now;
            if (stuck > 2) break;
            if (again != null) i = again;
        }
        throw new Lost("I couldn't reach " + name + ".");
    }

    private void type(String text) throws Exception {
        String t = safe(text);
        if (!t.matches("[A-Za-z0-9 \\-]+")) throw new Stuck("The TV can only take English letters and numbers when typing.");
        tv.sh("input text '" + t.replace(" ", "%s") + "'");
    }
}
