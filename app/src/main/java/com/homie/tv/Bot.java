package com.homie.tv;

import android.content.*;
import android.os.PowerManager;
import android.os.SystemClock;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/**
 * Takes commands from Telegram, from anywhere. This phone asks Telegram for new messages, so nothing has to be opened to the internet.
 * Only linked people are obeyed (they once sent the code from Homie's settings), unless the owner lets every account in.
 */
final class Bot {
    static final class Msg { long id, chat, from, date; String text = "", button = "", buttonId = ""; boolean direct; }
    static final class Refused extends IOException { final int code; Refused(int c, String m) { super(m); code = c; } }

    private static final String HELP = "Send me what you want on the TV, in English or Telugu. For example:\nopen jiotv and play 1404\nplay folk songs in youtube\nplay zee telugu\nsound penchu\nskip the ad\n\nOr send a YouTube link and it plays on the TV.\nSend stop to stop what I'm doing, or forget our chat to clear what I remember.";
    private final SharedPreferences prefs; private final Homie homie;
    private volatile Thread loop; private volatile HttpURLConnection waiting;
    private String code = ""; private long codeEnds, lockedUntil; private int wrong;
    private volatile CompletableFuture<Boolean> answer; private volatile long answerFrom; private volatile String answerKey = "";
    volatile String state = "Off";
    /** The phone may sleep while the bot waits; Telegram's answer wakes it. listen: until the next question is sent. job: until a command is answered. */
    private final PowerManager.WakeLock listen, job;
    private volatile long heard;

    Bot(Context c, Homie h) { prefs = c.getSharedPreferences("telegram", 0); homie = h;
        PowerManager p = c.getSystemService(PowerManager.class);
        listen = p.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "homie:listen"); listen.setReferenceCounted(false);
        job = p.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "homie:job"); job.setReferenceCounted(true);
    }

    /** Connects again if Telegram has been silent for too long (it answers every 50 seconds), or at once when the network changed. */
    void check(boolean now) {
        Thread t = loop; if (t == null) return;
        if (!now && SystemClock.elapsedRealtime() - heard < 90000) return;
        android.util.Log.i("Homie", "telegram reconnecting");
        listen.acquire(20000);
        HttpURLConnection c = waiting; if (c != null) new Thread(c::disconnect).start(); else t.interrupt(); // interrupt only ends a pause between tries
    }

    boolean set() { return !prefs.getString("token", "").isEmpty(); }
    boolean everyone() { return prefs.getBoolean("everyone", false); }
    void everyone(boolean on) { prefs.edit().putBoolean("everyone", on).apply(); }
    int people() { return allowed().size(); }
    private Set<String> allowed() { return prefs.getStringSet("people", Collections.emptySet()); }

    static boolean looksRight(String token) { return token.matches("[0-9]{6,15}:[A-Za-z0-9_-]{30,60}"); }

    /** A new bot starts with nobody linked. */
    void setToken(String t) { stop(); homie.talk.clear(); prefs.edit().clear().putString("token", t).commit(); }

    /** For ten minutes, whoever sends this code to the bot is linked. */
    synchronized String openDoor() { code = String.format(Locale.US, "%06d", new SecureRandom().nextInt(1000000)); codeEnds = System.currentTimeMillis() + 600000; wrong = 0; lockedUntil = 0; return code; }

    synchronized void start() {
        if (!set() || loop != null) return;
        heard = SystemClock.elapsedRealtime(); listen.acquire(20000);
        Thread t = new Thread(this::run, "telegram"); t.setDaemon(true); loop = t; t.start();
    }

    synchronized void stop() { Thread t = loop; loop = null; state = "Off"; HttpURLConnection c = waiting; if (t != null) t.interrupt(); if (c != null) new Thread(c::disconnect).start(); if (listen.isHeld()) listen.release(); }

    private void run() {
        Thread me = Thread.currentThread(); int failed = 0; state = "Connecting";
        while (loop == me) {
            try {
                JSONObject ask = new JSONObject().put("timeout", 50).put("offset", prefs.getLong("next", 0)).put("allowed_updates", new JSONArray(List.of("message", "callback_query")));
                JSONArray news = call("getUpdates", ask, 65000, true).optJSONArray("result");
                if (loop != me) return;
                if (!state.equals("Listening")) android.util.Log.i("Homie", "telegram listening");
                state = "Listening"; failed = 0;
                for (int i = 0; news != null && i < news.length(); i++) {
                    JSONObject u = news.getJSONObject(i);
                    prefs.edit().putLong("next", u.getLong("update_id") + 1).commit(); // first, so a command never runs twice
                    try { take(read(u)); } catch (JSONException | IOException e) { android.util.Log.w("Homie", "telegram message: " + e.getMessage()); }
                }
            } catch (Refused e) {
                if (loop != me) return;
                android.util.Log.w("Homie", "telegram refused " + e.code);
                if (e.code == 401 || e.code == 404) { state = "Telegram doesn't accept this token"; loop = null; return; }
                state = e.code == 409 ? "Another app is using this bot" : "Telegram is busy, trying again";
                rest(15);
            } catch (Exception e) {
                if (loop != me) return;
                state = "No internet, trying again";
                rest(Math.min(60, 2 << Math.min(5, failed++)));
            }
        }
    }

    /** The first tries keep the phone awake; after that it may sleep until the regular check. */
    private void rest(int seconds) { if (seconds <= 16) listen.acquire(seconds * 1000L + 20000); else if (listen.isHeld()) listen.release(); try { Thread.sleep(seconds * 1000L); } catch (InterruptedException ignored) { } }

    static Msg read(JSONObject u) {
        Msg m = new Msg(); JSONObject b = u.optJSONObject("callback_query"), x = b != null ? b.optJSONObject("message") : u.optJSONObject("message");
        if (x == null) return null;
        if (b != null) { m.button = b.optString("data"); m.buttonId = b.optString("id"); }
        JSONObject chat = x.optJSONObject("chat"), from = (b != null ? b : x).optJSONObject("from");
        if (chat == null || from == null) return null;
        m.chat = chat.optLong("id"); m.direct = "private".equals(chat.optString("type")); m.from = from.optLong("id"); m.date = x.optLong("date"); m.text = b != null ? "" : x.optString("text").trim();
        return m;
    }

    private void take(Msg m) throws IOException, JSONException {
        if (m == null || !m.direct) return; // never in groups
        boolean known = everyone() || allowed().contains("" + m.from);
        if (!m.button.isEmpty()) {
            call("answerCallbackQuery", new JSONObject().put("callback_query_id", m.buttonId), 15000, false);
            if (known) reply(m.from, m.button);
            return;
        }
        if (!known) { stranger(m); return; }
        if (m.text.isEmpty()) { send(m.chat, "I can only read text for now."); return; }
        if (m.text.startsWith("/start") || m.text.equals("/help")) { send(m.chat, HELP); return; }
        String t = m.text.toLowerCase(Locale.ROOT);
        if (t.matches("/?stop")) { homie.pilot.stop = true; send(m.chat, "Stopping."); return; }
        if (t.matches("yes|no|y|n|avunu|vaddu") && reply(m.from, (t.startsWith("y") || t.equals("avunu") ? "y" : "n") + answerKey)) return;
        if (System.currentTimeMillis() / 1000 - m.date > 180) { send(m.chat, "I was offline when you sent \"" + shorten(m.text) + "\", so I didn't do it. Send it again if you still want it."); return; }
        call("sendChatAction", new JSONObject().put("chat_id", m.chat).put("action", "typing"), 15000, false);
        if (m.text.contains("://") && Tube.link(m.text) == null) { send(m.chat, "I can only play links to YouTube videos."); return; }
        job.acquire(240000);
        homie.fromAfar(m.from, shorten(m.text), q -> ask(m, q), s -> {
            try { send(m.chat, s); } catch (Exception e) { android.util.Log.w("Homie", "telegram reply: " + e.getMessage()); }
            finally { try { job.release(); } catch (RuntimeException ignored) { } } // it may have run out by itself
        });
    }

    private void stranger(Msg m) throws IOException, JSONException {
        long now = System.currentTimeMillis(); boolean linked = false;
        synchronized (this) {
            if (now < lockedUntil) return;
            if (!code.isEmpty() && now < codeEnds && m.text.equals(code)) { Set<String> p = new HashSet<>(allowed()); p.add("" + m.from); prefs.edit().putStringSet("people", p).commit(); code = ""; linked = true; }
            else if (m.text.matches("[0-9 ]+") && ++wrong >= 5) { code = ""; wrong = 0; lockedUntil = now + 600000; } // no guessing
        }
        send(m.chat, linked ? "You're linked to Homie.\n\n" + HELP : "This is a private bot. To use it, open Homie's settings on the phone, tap Link a person and send me the code shown there.");
    }

    /** Asks yes or no in the chat; no answer within a minute means no. */
    private boolean ask(Msg m, String q) {
        CompletableFuture<Boolean> f = new CompletableFuture<>(); String key = Long.toHexString(new SecureRandom().nextLong());
        answerFrom = m.from; answerKey = key; answer = f;
        try {
            JSONArray row = new JSONArray().put(new JSONObject().put("text", "Yes, do it").put("callback_data", "y" + key)).put(new JSONObject().put("text", "No").put("callback_data", "n" + key));
            call("sendMessage", new JSONObject().put("chat_id", m.chat).put("text", q).put("reply_markup", new JSONObject().put("inline_keyboard", new JSONArray().put(row))), 15000, false);
            return f.get(60, TimeUnit.SECONDS);
        } catch (Exception e) { return false; } finally { answer = null; }
    }

    private boolean reply(long from, String b) {
        CompletableFuture<Boolean> f = answer;
        if (f == null || from != answerFrom || !b.substring(1).equals(answerKey)) return false;
        f.complete(b.charAt(0) == 'y'); return true;
    }

    private static String shorten(String s) { return s.length() > 300 ? s.substring(0, 300) : s; }

    private void send(long chat, String s) throws IOException, JSONException { call("sendMessage", new JSONObject().put("chat_id", chat).put("text", s), 15000, false); }

    /** The address holds the token, so errors never carry the address. */
    private JSONObject call(String what, JSONObject body, int patience, boolean poll) throws IOException {
        int code; String text;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://api.telegram.org/bot" + prefs.getString("token", "") + "/" + what).openConnection();
            if (poll) waiting = c;
            try {
                c.setConnectTimeout(15000); c.setReadTimeout(patience); c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
                byte[] q = body.toString().getBytes(StandardCharsets.UTF_8); c.setFixedLengthStreamingMode(q.length); // sent now, not when we start to wait
                try (OutputStream o = c.getOutputStream()) { o.write(q); }
                if (poll && listen.isHeld()) listen.release();
                code = c.getResponseCode();
                if (poll) { listen.acquire(20000); heard = SystemClock.elapsedRealtime(); }
                ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192];
                try (InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream()) { for (int n; in != null && (n = in.read(buf)) > 0; ) b.write(buf, 0, n); }
                text = new String(b.toByteArray(), StandardCharsets.UTF_8);
            } finally { if (poll) waiting = null; c.disconnect(); }
        } catch (IOException | RuntimeException e) { throw new IOException(e.getClass().getSimpleName()); }
        try { JSONObject r = new JSONObject(text); if (r.optBoolean("ok")) return r; } catch (JSONException ignored) { }
        throw new Refused(code, "Telegram said " + code);
    }
}
