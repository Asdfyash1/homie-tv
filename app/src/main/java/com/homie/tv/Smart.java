package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** The bigger model on this phone. It answers questions, picks things to watch and finds another way when a step fails. */
final class Smart {
    static final class Answer { String say = ""; List<JSONObject> steps = new ArrayList<>(); }

    private final Context ctx; private final Brain engine; private String start, grammar;

    Smart(Context c) { ctx = c; engine = new Brain(c, "smart.gguf", 18766, 2048); }

    boolean here() { return engine.model().exists(); }

    private String asset(String n) throws IOException { try (InputStream in = ctx.getAssets().open(n)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); return new String(o.toByteArray(), StandardCharsets.UTF_8).trim(); } }

    /** Loads the model and lets it read its rules, so the first real question is quicker. */
    synchronized void warm() { if (here()) try { rules(); engine.write(new JSONObject().put("prompt", start).put("n_predict", 0), 90000); } catch (Exception e) { android.util.Log.w("Homie", "smart warm-up: " + e.getMessage()); } }

    private void rules() throws IOException {
        if (start != null) return;
        grammar = asset("smart.gbnf"); start = "<|im_start|>system\n" + asset("smart.txt") + "<|im_end|>\n<|im_start|>user\nApp: ";
    }

    synchronized Answer think(String app, String screen, String said) throws Exception {
        rules();
        String p = start + plain(app) + "." + (screen.isEmpty() ? "" : " On screen: " + plain(screen) + ".") + " Said: " + plain(said)
                + "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
        JSONObject a = new JSONObject(engine.write(new JSONObject().put("prompt", p).put("n_predict", 160).put("grammar", grammar), 60000));
        Answer r = new Answer(); r.say = a.optString("say").trim(); r.steps = Brain.steps(a.getJSONArray("steps").toString());
        return r;
    }

    private static String plain(String s) { return s.replace("<|", "").replace('\n', ' '); }
}
