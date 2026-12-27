package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** A language model running inside this phone. The small trained one turns commands into steps. */
final class Brain {
    private final int port, room; private final String file;
    private final Context ctx;
    private final String secret = UUID.randomUUID().toString();
    private Process server;

    Brain(Context c) { this(c, "tv.gguf", 18765, 1024); }
    Brain(Context c, String file, int port, int room) { ctx = c; this.file = file; this.port = port; this.room = room; }

    File model() { return new File(ctx.getExternalFilesDir(null), file); }

    static String prompt(String cleaned) {
        return "<|im_start|>system\nTV command to JSON steps.<|im_end|>\n<|im_start|>user\n" + cleaned.replace("<|", "")
                + "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    }

    synchronized void start() throws Exception {
        boolean held = server != null && server.isAlive() && held();
        if (server != null && server.isAlive() && !held && healthy()) return;
        if (held) android.util.Log.i("Homie", file + " was held on the slow cores, starting it again");
        stop();
        // A program started while this app is in the background stays on the slow cores for good, so wait until the app is let out.
        for (int i = 0; i < 30 && slow(group("self")); i++) Thread.sleep(100);
        if (!model().exists()) throw new IOException("The command model isn't on this phone yet.");
        String lib = ctx.getApplicationInfo().nativeLibraryDir;
        ProcessBuilder p = new ProcessBuilder(lib + "/libhomie_llm.so", "-m", model().getPath(), "--host", "127.0.0.1", "--port", "" + port,
                "-c", "" + room, "-t", "4", "-np", "1", "--api-key", secret, "--no-webui");
        p.environment().put("LD_LIBRARY_PATH", lib);
        p.environment().put("HOME", ctx.getCacheDir().getPath());
        p.redirectErrorStream(true).redirectOutput(new File(ctx.getCacheDir(), file + ".log"));
        server = p.start();
        for (int i = 0; i < 240; i++) {
            if (!server.isAlive()) throw new IOException("The command model stopped while starting.");
            if (healthy()) return;
            Thread.sleep(250);
        }
        stop();
        throw new IOException("The command model took too long to start.");
    }

    private static String group(String pid) {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/" + pid + "/cpuset"))) { String l = r.readLine(); return l == null ? "" : l; } catch (IOException e) { return ""; }
    }

    static boolean slow(String group) { return group.startsWith("/background") || group.startsWith("/restricted") || group.startsWith("/system-background"); }

    /** Is the model kept on the slow cores although this app no longer is? */
    private boolean held() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("pid=(\\d+)").matcher(String.valueOf(server));
        return m.find() && slow(group(m.group(1))) && !slow(group("self"));
    }

    synchronized void stop() { if (server != null) server.destroy(); server = null; }

    private boolean healthy() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/health").openConnection();
            c.setConnectTimeout(500); c.setReadTimeout(1000);
            return c.getResponseCode() == 200;
        } catch (IOException e) { return false; }
    }

    List<JSONObject> think(String cleaned) throws Exception {
        return sameNumber(cleaned, steps(write(new JSONObject().put("prompt", prompt(cleaned)).put("n_predict", 140), 45000)));
    }

    /** Sends one request to the model and returns what it wrote. */
    String write(JSONObject q, int patience) throws Exception {
        start();
        HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + "/completion").openConnection();
        c.setConnectTimeout(2000); c.setReadTimeout(patience); c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Authorization", "Bearer " + secret);
        q.put("temperature", 0).put("cache_prompt", true);
        try (OutputStream o = c.getOutputStream()) { o.write(q.toString().getBytes(StandardCharsets.UTF_8)); }
        try (InputStream in = answer(c)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return new JSONObject(new String(b.toByteArray(), StandardCharsets.UTF_8)).getString("content");
        }
    }

    private InputStream answer(HttpURLConnection c) throws IOException {
        try { return c.getInputStream(); }
        catch (SocketTimeoutException e) { stop(); throw new IOException("That took me too long. Say it again."); } // a fresh start, not a queue of old questions
    }

    /** If one number was said and the answer has a different one, the said number wins. */
    static List<JSONObject> sameNumber(String said, List<JSONObject> steps) throws JSONException {
        List<String> n = new ArrayList<>();
        for (String w : said.split(" ")) if (w.matches("[0-9]{3,4}")) n.add(w);
        List<JSONObject> c = new ArrayList<>();
        for (JSONObject s : steps) if (s.has("number")) c.add(s);
        if (n.size() == 1 && c.size() == 1) c.get(0).put("number", Integer.parseInt(n.get(0)));
        return steps;
    }

    private static final Set<String> DO = new HashSet<>(Arrays.asList("open channel play search pick volume mute unmute off move press ask select find type".split(" ")));
    private static final Set<String> KEYS = new HashSet<>(Arrays.asList("ok back home play pause chup chdown forward rewind".split(" ")));
    private static final Set<String> DIRS = new HashSet<>(Arrays.asList("up down left right".split(" ")));

    /** Only known steps with sensible values get through; anything else rejects the whole answer. */
    static List<JSONObject> steps(String text) throws JSONException {
        int a = text.indexOf('['), z = text.lastIndexOf(']');
        if (a < 0 || z < a) throw new JSONException("no steps");
        JSONArray arr = new JSONArray(text.substring(a, z + 1));
        if (arr.length() > 8) throw new JSONException("too many steps");
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject s = arr.getJSONObject(i); String d = s.getString("do"); boolean ok = DO.contains(d);
            switch (d) {
                case "open": ok = !s.optString("app").isEmpty(); break;
                case "channel": ok = s.has("number") ? s.getInt("number") >= 0 && s.getInt("number") <= 9999 : !s.optString("name").isEmpty(); break;
                case "play": ok = !s.optString("title").isEmpty(); break;
                case "search": case "type": ok = !s.optString("text").isEmpty(); break;
                case "select": case "find": ok = !s.optString("name").isEmpty(); break;
                case "pick": ok = s.getInt("n") == -1 || s.getInt("n") > 0 && s.getInt("n") < 30; break;
                case "press": ok = KEYS.contains(s.getString("key")); break;
                case "move": ok = DIRS.contains(s.getString("dir")) && s.optInt("by", 1) > 0 && s.optInt("by", 1) <= 20; break;
                case "volume": ok = ("up".equals(s.getString("dir")) || "down".equals(s.getString("dir"))) && s.optInt("by", 3) > 0 && s.optInt("by", 3) <= 30; break;
                default:
            }
            if (!ok) throw new JSONException("bad step " + s);
            out.add(s);
        }
        return out;
    }
}
