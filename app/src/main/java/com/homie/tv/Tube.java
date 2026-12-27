package com.homie.tv;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Finds the real video on YouTube, so Homie opens exactly that one and never an advert at the top of the results. */
final class Tube {
    static final class Video { String id, title; int seconds; }

    static List<Video> search(String q) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("https://www.youtube.com/youtubei/v1/search?prettyPrint=false").openConnection();
        try {
            c.setConnectTimeout(6000); c.setReadTimeout(9000); c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
            JSONObject client = new JSONObject().put("clientName", "WEB").put("clientVersion", "2.20240801.00.00").put("hl", "en").put("gl", "IN");
            JSONObject ask = new JSONObject().put("context", new JSONObject().put("client", client)).put("query", q).put("params", "EgIQAQ=="); // videos only
            c.getOutputStream().write(ask.toString().getBytes(StandardCharsets.UTF_8));
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384];
            try (InputStream in = c.getInputStream()) { for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); }
            return videos(new JSONObject(new String(o.toByteArray(), StandardCharsets.UTF_8)));
        } finally { c.disconnect(); }
    }

    private static final java.util.regex.Pattern LINK = java.util.regex.Pattern.compile("(?:youtu\\.be/|youtube\\.com/(?:shorts/|live/|embed/|watch\\?(?:\\S*&)?v=))([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])");

    /** The video in a YouTube link, or null. */
    static String link(String text) { java.util.regex.Matcher m = LINK.matcher(text); return m.find() ? m.group(1) : null; }

    /** The title of a video; the id's own link when YouTube doesn't say. */
    static String title(String id) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://www.youtube.com/oembed?format=json&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3D" + id).openConnection();
            c.setConnectTimeout(3000); c.setReadTimeout(3000);
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096];
            try (InputStream in = c.getInputStream()) { for (int k; (k = in.read(b)) > 0; ) o.write(b, 0, k); }
            return new JSONObject(new String(o.toByteArray(), StandardCharsets.UTF_8)).getString("title");
        } catch (Exception e) { return "your YouTube link"; }
    }

    static List<Video> videos(Object x) { List<Video> l = new ArrayList<>(); walk(x, l); return l; }

    private static void walk(Object x, List<Video> l) {
        if (x instanceof JSONArray) for (int i = 0; i < ((JSONArray) x).length(); i++) walk(((JSONArray) x).opt(i), l);
        if (!(x instanceof JSONObject)) return;
        JSONObject o = (JSONObject) x;
        for (Iterator<String> i = o.keys(); i.hasNext(); ) {
            String k = i.next();
            if (k.equals("adSlotRenderer") || k.startsWith("promoted")) continue;
            JSONObject v = k.equals("videoRenderer") ? o.optJSONObject(k) : null;
            if (v == null) { walk(o.opt(k), l); continue; }
            Video n = new Video(); n.id = v.optString("videoId"); StringBuilder t = new StringBuilder();
            JSONArray runs = v.optJSONObject("title") == null ? null : v.optJSONObject("title").optJSONArray("runs");
            for (int r = 0; runs != null && r < runs.length(); r++) t.append(runs.optJSONObject(r).optString("text"));
            n.title = t.toString();
            JSONObject len = v.optJSONObject("lengthText");
            if (len != null) for (String p : len.optString("simpleText").split(":")) if (p.matches("\\d+")) n.seconds = n.seconds * 60 + Integer.parseInt(p);
            if (n.id.matches("[A-Za-z0-9_-]{11}")) l.add(n);
        }
    }

    /** YouTube's own order, but the title should fit what was asked, and a movie should be as long as one. any: one of the good ones, for "play something". */
    static Video best(List<Video> l, String q, boolean any) {
        Set<String> want = new HashSet<>(Arrays.asList(Words.key(q).split(" "))); boolean movie = want.contains("movie") || want.contains("cinema");
        want.removeAll(Arrays.asList("full", "movie", "cinema", "video", "videos", "song", "songs", "the", "a", "for", "in", "on", "of"));
        List<Video> good = new ArrayList<>(); Video top = null; double high = -99;
        for (int i = 0; i < l.size() && i < 12; i++) {
            Video v = l.get(i); List<String> has = Arrays.asList(Words.key(v.title).split(" ")); int hit = 0;
            for (String w : want) if (has.contains(w)) hit++;
            double s = (want.isEmpty() ? 0 : 6.0 * hit / want.size()) - i * .5;
            if (movie && v.seconds > 0 && v.seconds < 3600) s -= 5;
            if (v.seconds > 0 && v.seconds < 60) s -= 2;
            if (s > high) { high = s; top = v; }
            if (i < 6 && !(movie && v.seconds < 3600) && v.seconds >= 60) good.add(v);
        }
        return any && !good.isEmpty() ? good.get(new Random().nextInt(good.size())) : top;
    }
}
