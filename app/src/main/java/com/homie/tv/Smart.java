package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** The bigger model on this phone. It answers questions, picks things to watch and finds another way when a step fails. */
final class Smart {
    static final class Answer { String say = ""; List<JSONObject> steps = new ArrayList<>(); }

    private final Context ctx; private final Brain engine; private String rules; private JSONObject shape;

    Smart(Context c) { ctx = c; engine = new Brain(c, "smart.gguf", 18766, 2048); }

    boolean here() { return engine.model().exists(); }

    private String asset(String n) throws IOException { try (InputStream in = ctx.getAssets().open(n)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); return new String(o.toByteArray(), StandardCharsets.UTF_8).trim(); } }

    /** Loads the model and lets it read its rules, so the first real question is quicker. */
    void warm() { if (here()) try { think("home", "", "hello"); } catch (Exception e) { android.util.Log.w("Homie", "smart warm-up: " + e.getMessage()); } }

    synchronized Answer think(String app, String screen, String said) throws Exception {
        if (rules == null) { shape = new JSONObject(asset("smart.json")); rules = asset("smart.txt"); }
        String p = "<|im_start|>system\n" + rules + "<|im_end|>\n<|im_start|>user\nApp open: " + plain(app) + "\n" + (screen.isEmpty() ? "" : "On screen: " + plain(screen) + "\n") + "Said: " + plain(said)
                + "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
        JSONObject a = new JSONObject(engine.write(new JSONObject().put("prompt", p).put("n_predict", 160).put("json_schema", shape), 60000));
        Answer r = new Answer(); r.say = a.optString("say").trim(); r.steps = Brain.steps(a.getJSONArray("steps").toString());
        return r;
    }

    private static String plain(String s) { return s.replace("<|", "").replace('\n', ' '); }
}
