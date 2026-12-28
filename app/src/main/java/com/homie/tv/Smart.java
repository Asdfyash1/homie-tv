package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** The bigger model on this phone. It answers questions, picks things to watch and finds another way when a step fails. */
final class Smart {
    static final class Answer { String need = "talk", say = "", line = "", raw = ""; List<JSONObject> steps = new ArrayList<>(); }

    private final Context ctx; private final Brain engine; private String start, grammar; private Map<String, String> telugu;
    /** For a greeting the model has no way to write a step for the TV. */
    private static final String TALK = "root ::= \"{\\\"need\\\":\\\"talk\\\",\\\"say\\\":\\\"\" [^\"\\\\\\x00-\\x1f]{1,90} \"\\\"}\"";

    Smart(Context c) { ctx = c; engine = new Brain(c, "smart.gguf", 18766, 3072); }

    boolean here() { return engine.model().exists(); }

    private String asset(String n) throws IOException { try (InputStream in = ctx.getAssets().open(n)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); return new String(o.toByteArray(), StandardCharsets.UTF_8).trim(); } }

    /** Loads the model and lets it read its rules, so the first real question is quicker. */
    synchronized void warm() { if (here()) try { rules(); engine.write(new JSONObject().put("prompt", start + "<|im_start|>user\nApp: ").put("n_predict", 0), 90000); } catch (Exception e) { android.util.Log.w("Homie", "smart warm-up: " + e.getMessage()); } }

    private void rules() throws IOException {
        if (start != null) return;
        grammar = asset("smart.gbnf"); start = "<|im_start|>system\n" + asset("smart.txt") + "<|im_end|>\n"; telugu = new HashMap<>();
        for (String l : asset("telugu.txt").split("\n")) { String[] x = l.trim().split("=", 2); if (x.length == 2) telugu.put(x[0], x[1]); }
    }

    /** past: earlier messages of this person and Homie's answers, oldest first. It decides first what they need; that decides what the TV may do. */
    synchronized Answer think(String app, String screen, String said, List<String[]> past, boolean talk) throws Exception {
        rules();
        StringBuilder before = new StringBuilder(start), known = new StringBuilder(said);
        for (String[] x : past) { before.append("<|im_start|>user\n").append(x[0].startsWith("App: ") ? plain(x[0]) : "App: tv. Said: " + plain(x[0])).append(REPLY).append(plain(x[1])).append("<|im_end|>\n"); known.append(' ').append(x[0]).append(' ').append(x[1]); }
        // word for word what the next message will find in the past, so the model needn't read it again
        String line = "App: " + plain(app) + "." + (screen.isEmpty() ? "" : " On screen: " + plain(screen) + ".") + plain(Words.reminder(said, past)) + " Said: " + plain(Words.gloss(said, telugu));
        String p = before + "<|im_start|>user\n" + line + REPLY;
        String wrote = engine.write(new JSONObject().put("prompt", p).put("n_predict", 200).put("grammar", talk ? TALK : Words.hears(said) != null ? only(grammar, Words.hears(said)) : Words.broken(screen) && Words.trouble(said) ? repair(grammar, screen) : grammar(grammar, screen)), 60000);
        JSONObject a = new JSONObject(wrote);
        Answer r = new Answer(); r.line = line; r.need = a.getString("need"); String say = a.optString("say"); r.say = say.trim(); r.steps = steps(a);
        if (r.need.equals("talk")) r.say = Words.yours(said, r.say);
        if (r.need.equals("louder") || r.need.equals("quieter")) r.steps.get(0).put("by", Words.amount(said));
        r.raw = r.say.equals(say) ? wrote : Talk.answer(r.say, r.steps);
        for (Iterator<JSONObject> i = r.steps.iterator(); i.hasNext(); ) { // it may repeat a channel number, never make one up
            JSONObject s = i.next();
            if (s.has("number") && !known.toString().matches("(?s).*(?<![0-9])" + s.getInt("number") + "(?![0-9]).*")) { i.remove(); if (r.steps.isEmpty()) r.say = "I don't know that channel's number."; }
        }
        if (app.equals("jiotv")) live(r);
        return r;
    }

    /** What the TV does for each need. The model writes only what it had to choose, which keeps its answers short and quick. */
    static List<JSONObject> steps(JSONObject a) throws JSONException {
        String l;
        switch (a.getString("need")) {
            case "louder": l = "[{'do':'volume','dir':'up','by':5}]"; break;
            case "quieter": l = "[{'do':'volume','dir':'down','by':5}]"; break;
            case "pause": l = "[{'do':'press','key':'pause'}]"; break;
            case "resume": l = "[{'do':'press','key':'play'}]"; break;
            case "off": l = "[{'do':'off'}]"; break;
            case "next": l = "[{'do':'another'}]"; break;
            case "watch": return new ArrayList<>(List.of(new JSONObject().put("do", "open").put("app", "youtube"), new JSONObject().put("do", "play").put("title", a.getString("title"))));
            case "fix": case "choose": return new ArrayList<>(List.of(new JSONObject().put("do", "select").put("name", a.getString("name"))));
            case "do": return Brain.steps(a.getJSONArray("steps").toString());
            default: return new ArrayList<>();
        }
        return Brain.steps(l);
    }

    /** Live TV can't be paused, and "another one" there is the next channel. */
    static void live(Answer r) throws JSONException {
        JSONObject s = r.need.equals("pause") ? new JSONObject().put("do", "mute") : r.need.equals("resume") ? new JSONObject().put("do", "unmute") : r.need.equals("next") ? new JSONObject().put("do", "press").put("key", "chup") : null;
        if (s != null) { r.steps.clear(); r.steps.add(s); }
    }

    /** The need is plain; the model only finds the words. */
    static String only(String g, String need) { return "root ::= \"{\\\"need\\\":\\\"" + need + "\\\",\\\"say\\\":\\\"\" text \"\\\"}\"\n" + g.substring(g.indexOf('\n') + 1); }

    /** The TV shows an error and they complain: press its button or explain, nothing else. */
    static String repair(String g, String screen) { return grammar(TALK + " FIX \n" + g.substring(g.indexOf('\n') + 1), screen); }

    /** Lets the model choose only among the buttons or titles that really are on the screen. */
    static String grammar(String g, String screen) {
        boolean error = Words.error(screen); List<String> all = new ArrayList<>(), good = new ArrayList<>();
        for (String x : screen.split("\\|")) {
            x = plain(x).trim();
            if (x.isEmpty() || x.length() > (error ? 30 : 70)) continue;
            String q = "\"" + x.replaceAll("[\"\\\\\\p{Cntrl}]", "") + "\""; all.add(q);
            if (!Words.key(x).matches("(.* )?(exit|close|cancel|back|dismiss|check|settings|help|report)( .*)?")) good.add(q);
        }
        if (error && !good.isEmpty()) all = good;
        return g.replace(" FIX ", all.isEmpty() ? " " : " | \"{\\\"need\\\":\\\"" + (error ? "fix" : "choose") + "\\\",\" \"\\\"name\\\":\\\"\" (" + String.join(" | ", all) + ") \"\\\",\" \"\\\"say\\\":\\\"\" text \"\\\"}\" ");
    }

    private static final String REPLY = "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    private static String plain(String s) { return s.replace("<|", "").replace('\n', ' '); }
}
