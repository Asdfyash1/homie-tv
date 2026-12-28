package com.homie.tv;

import android.content.*;
import java.util.*;
import org.json.*;

/** What was said lately, kept apart for each person and only on this phone. */
final class Talk {
    /** A message and its answer count as two: 20 messages at most, then the older half goes. Dropping half at once keeps the model's cache useful. */
    private static final int PAIRS = 10, PEOPLE = 30;
    private final SharedPreferences prefs;

    Talk(Context c) { prefs = c.getSharedPreferences("talk", 0); }

    /** Oldest first: {what they said, Homie's answer as the smart model writes it}. */
    synchronized List<String[]> past(String who) {
        List<String[]> l = new ArrayList<>();
        try { JSONArray a = new JSONArray(prefs.getString(who, "[]")); for (int i = 0; i < a.length(); i++) l.add(new String[]{a.getJSONArray(i).getString(0), a.getJSONArray(i).getString(1)}); } catch (JSONException ignored) { }
        return l;
    }

    synchronized void add(String who, String said, String answer) {
        List<String[]> l = past(who); l.add(new String[]{said.length() > 340 ? said.substring(0, 340) : said, answer});
        JSONArray a = new JSONArray(); for (String[] x : trim(l)) a.put(new JSONArray(Arrays.asList(x)));
        SharedPreferences.Editor e = prefs.edit();
        if (!prefs.contains(who) && prefs.getAll().size() >= PEOPLE) e.clear();
        e.putString(who, a.toString()).apply();
    }

    synchronized void forget(String who) { prefs.edit().remove(who).apply(); }
    synchronized void clear() { prefs.edit().clear().apply(); }

    static List<String[]> trim(List<String[]> l) { return l.size() <= PAIRS ? l : new ArrayList<>(l.subList(l.size() - PAIRS / 2, l.size())); }
    /** In the same words the smart model uses. */
    static String answer(String say, List<JSONObject> steps) { return "{\"need\":\"" + (steps.isEmpty() ? "talk" : "do") + "\",\"say\":" + JSONObject.quote(cut(say)).replace("\\/", "/") + (steps.isEmpty() ? "" : ",\"steps\":" + new JSONArray(steps).toString().replace("\\/", "/")) + "}"; }
    private static String cut(String s) { s = s.replace('\n', ' '); return s.length() > 160 ? s.substring(0, 160) : s; }
}
