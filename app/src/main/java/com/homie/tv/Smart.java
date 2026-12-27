package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** The bigger model on this phone. It answers questions, picks things to watch and finds another way when a step fails. */
final class Smart {
    static final class Answer { String say = "", line = ""; List<JSONObject> steps = new ArrayList<>(); }

    private final Context ctx; private final Brain engine; private String start, grammar;
    /** While only talking the model has no way to write a step for the TV. */
    private static final String TALK = "root ::= \"{\\\"say\\\":\\\"\" [^\"\\\\\\x00-\\x1f]{1,150} \"\\\",\\\"steps\\\":[]}\"";

    Smart(Context c) { ctx = c; engine = new Brain(c, "smart.gguf", 18766, 3072); }

    boolean here() { return engine.model().exists(); }

    private String asset(String n) throws IOException { try (InputStream in = ctx.getAssets().open(n)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); return new String(o.toByteArray(), StandardCharsets.UTF_8).trim(); } }

    /** Loads the model and lets it read its rules, so the first real question is quicker. */
    synchronized void warm() { if (here()) try { rules(); engine.write(new JSONObject().put("prompt", start + "<|im_start|>user\nApp: ").put("n_predict", 0), 90000); } catch (Exception e) { android.util.Log.w("Homie", "smart warm-up: " + e.getMessage()); } }

    private void rules() throws IOException {
        if (start != null) return;
        grammar = asset("smart.gbnf"); start = "<|im_start|>system\n" + asset("smart.txt") + "<|im_end|>\n" + EXAMPLE;
    }

    /** past: earlier messages of this person and Homie's answers, oldest first. */
    synchronized Answer think(String app, String screen, String said, List<String[]> past, boolean talk) throws Exception {
        rules();
        StringBuilder before = new StringBuilder(start), known = new StringBuilder(said);
        for (String[] x : past) { before.append("<|im_start|>user\n").append(x[0].startsWith("App: ") ? plain(x[0]) : "App: tv. Said: " + plain(x[0])).append(REPLY).append(plain(x[1])).append("<|im_end|>\n"); known.append(' ').append(x[0]).append(' ').append(x[1]); }
        // word for word what the next message will find in the past, so the model needn't read it again
        String line = talk ? "App: tv. Just talking." + plain(Words.reminder(said, past)) + " Said: " + plain(said) : "App: " + plain(app) + "." + (screen.isEmpty() ? "" : " On screen: " + plain(screen) + ".") + " Said: " + plain(said);
        String p = before + "<|im_start|>user\n" + line + REPLY;
        JSONObject a = new JSONObject(engine.write(new JSONObject().put("prompt", p).put("n_predict", 160).put("grammar", talk ? TALK : grammar), 60000));
        Answer r = new Answer(); r.line = line; r.say = a.optString("say").trim(); if (talk) r.say = Words.yours(said, r.say); r.steps = Brain.steps(a.getJSONArray("steps").toString());
        for (Iterator<JSONObject> i = r.steps.iterator(); i.hasNext(); ) { // it may repeat a channel number, never make one up
            JSONObject s = i.next();
            if (s.has("number") && !known.toString().matches("(?s).*(?<![0-9])" + s.getInt("number") + "(?![0-9]).*")) { i.remove(); if (r.steps.isEmpty()) r.say = "I don't know that channel's number."; }
        }
        return r;
    }

    private static String example(String said, String say) { return "<|im_start|>user\nApp: tv. Just talking. Said: " + said + REPLY + "{\"say\":\"" + say + "\",\"steps\":[]}<|im_end|>\n"; }

    private static final String REPLY = "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    /** A short talk that shows how to use what was said before. */
    private static final String EXAMPLE = example("my dog is called bruno and i work in a bank", "Bruno is a lovely name! How is work at the bank?") + example("what is my dog called", "Your dog is called Bruno.") + example("where do i work", "You work in a bank.");
    private static String plain(String s) { return s.replace("<|", "").replace('\n', ' '); }
}
