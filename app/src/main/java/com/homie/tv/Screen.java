package com.homie.tv;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** What is on the TV right now, read as text. */
final class Screen {
    static final class Item {
        String label; int l, t, r, b; boolean focused, clickable, lit; // lit: on a white background, which is how YouTube marks the selected button
        int x() { return (l + r) / 2; }
        int y() { return (t + b) / 2; }
    }
    final List<Item> items = new ArrayList<>();
    Item focus;
    String all = "";
    boolean hidden; // the app lets nobody look
    boolean seen; int h = 720; // seen: read from a picture

    static Screen parse(String xml) throws Exception {
        Screen s = new Screen();
        int a = xml.indexOf("<?xml"), z = xml.lastIndexOf("</hierarchy>");
        if (a < 0 || z < 0) return s;
        Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.substring(a, z + 12).getBytes(StandardCharsets.UTF_8)));
        s.walk(d.getDocumentElement());
        StringBuilder b = new StringBuilder();
        for (Item i : s.items) b.append(i.label).append('\n');
        s.all = b.toString();
        return s;
    }

    private String walk(Element e) {
        String own = e.getAttribute("text").trim();
        if (own.isEmpty()) own = e.getAttribute("content-desc").trim();
        StringBuilder kids = new StringBuilder();
        int at = items.size();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element) { String k = walk((Element) n); if (!k.isEmpty()) kids.append(k).append(' '); }
        String label = own.isEmpty() ? kids.toString().trim() : own;
        Matcher m = Pattern.compile("\\[(-?\\d+),(-?\\d+)\\]\\[(-?\\d+),(-?\\d+)\\]").matcher(e.getAttribute("bounds"));
        if (m.matches()) {
            Item i = new Item();
            i.label = label; i.l = Integer.parseInt(m.group(1)); i.t = Integer.parseInt(m.group(2));
            i.r = Integer.parseInt(m.group(3)); i.b = Integer.parseInt(m.group(4));
            i.focused = "true".equals(e.getAttribute("focused"));
            i.clickable = "true".equals(e.getAttribute("clickable")) || "true".equals(e.getAttribute("focusable"));
            boolean wholeScreen = i.r - i.l > 1200 && i.b - i.t > 600;
            if (i.focused && !wholeScreen) focus = i;
            if (!wholeScreen && i.r > i.l && i.b > i.t && (i.clickable || !own.isEmpty())) items.add(at, i);
        }
        return label.length() > 200 ? "" : label;
    }

    /** Best item for a spoken name, or null. Exact beats starts-with beats contains beats most-words-match. */
    Item find(String name) {
        String q = Words.key(name);
        if (q.isEmpty()) return null;
        Item best = null; double top = 0;
        for (Item i : items) {
            String k = Words.key(i.label);
            if (k.isEmpty()) continue;
            double v = 0;
            if (k.equals(q)) v = 4;
            else if ((k + " ").startsWith(q + " ")) v = 3;
            else if ((" " + k + " ").contains(" " + q + " ")) v = 2;
            else {
                List<String> kw = Arrays.asList(k.split(" ")); int hit = 0; String[] qw = q.split(" ");
                for (String w : qw) if (kw.contains(w)) hit++;
                if (qw.length > 1 && hit * 3 >= qw.length * 2) v = 1;
                else if (q.replace(" ", "").equals(k.replace(" ", ""))) v = 3.5;
            }
            if (v > 0) v += (i.clickable ? .3 : 0) - Math.min(k.length(), 200) / 1000.0;
            if (v > top) { top = v; best = i; }
        }
        return best;
    }

    /** The n-th choice (-1 = last) in the row that is selected now, left to right; or in the list, top to bottom. */
    Item nth(int n) {
        if (focus == null) return null;
        List<Item> row = new ArrayList<>(), col = new ArrayList<>();
        for (Item i : items) {
            if (!i.clickable) continue;
            boolean inside = false;
            for (Item o : items) if (o != i && o.clickable && o.l <= i.l && o.t <= i.t && o.r >= i.r && o.b >= i.b && (o.r - o.l) * (o.b - o.t) > (i.r - i.l) * (i.b - i.t)
                    && (o == focus)) inside = true;
            if (inside) continue;
            if (Math.abs(i.y() - focus.y()) < (focus.b - focus.t) / 2 && Math.abs((i.b - i.t) - (focus.b - focus.t)) < (focus.b - focus.t) * .4) row.add(i);
            if (Math.abs(i.x() - focus.x()) < 40 && Math.abs((i.r - i.l) - (focus.r - focus.l)) < 80) col.add(i);
        }
        List<Item> use = row.size() > 1 ? row : col;
        boolean across = use == row;
        use.sort((p, q) -> across ? p.l - q.l : p.t - q.t);
        int k = n < 0 ? use.size() - 1 : n - 1;
        return k >= 0 && k < use.size() ? use.get(k) : null;
    }

    /** Channel names JioTV shows while channel n opens: "1433 : Star Maa Movies", and the channels above and below it. Empty while n isn't shown. */
    Map<Integer, String> channels(int n) {
        Map<Integer, String> found = new TreeMap<>(); Item main = null;
        for (Item i : items) { Matcher m = Pattern.compile("" + n + " ?[:;.] ?(\\p{L}.{1,40})").matcher(i.label); if (m.matches() && i.t > h / 2 && !i.label.contains("\n")) { main = i; found.put(n, m.group(1).trim()); break; } }
        if (main == null) return found;
        for (Item i : items) {
            if (i.t < h / 2 || i.l > h / 5) continue;
            Matcher m = Pattern.compile("([1-9][0-9]{2,3})(?: +(\\p{L}.{1,40}))?").matcher(i.label);
            if (!m.matches() || Integer.parseInt(m.group(1)) == n) continue;
            String name = m.group(2);
            if (name == null) for (Item o : items) if (o != i && o.l > i.l && o.l < main.l && Math.abs(o.y() - i.y()) < h / 60 && o.label.matches("\\p{L}.{1,40}")) name = o.label;
            if (name != null) found.put(Integer.parseInt(m.group(1)), name.trim());
        }
        return found;
    }

    /** The name of what is selected now, or "". Titles sit in or just below their picture. */
    String on() {
        if (focus == null) return "";
        String l = focus.label;
        if (l.trim().isEmpty()) for (Item i : items) if (i.label.trim().length() > 2 && i.x() >= focus.l && i.x() <= focus.r && i.y() >= focus.t && i.y() <= focus.b + h / 9) { l = i.label; break; }
        l = l.replace('\n', ' ').trim(); return l.length() > 80 ? l.substring(0, 80) : l;
    }

    /** The button that tries again after an error, or null. */
    Item retry() { for (String n : new String[]{"retry", "try again", "reload", "refresh"}) for (Item i : items) if (Words.key(i.label).equals(n)) return i; return null; }

    /** The Skip button of an advert, or null. */
    Item skip() { for (Item i : items) if (i.t > h / 2 && Words.key(i.label).matches("skip( ads?)?( [0-9l]+.*)?")) return i; return null; }

    /** The digits in JioTV's "Channel" box at the right of the screen, or null when it isn't open. */
    String channelBox() {
        Item label = null;
        for (Item i : items) {
            Matcher m = Pattern.compile("(?i)channel\\W*([0-9]{1,4}).*").matcher(i.label);
            if (i.l > h && i.t < h / 3) { if (m.matches()) return m.group(1); if (i.label.equalsIgnoreCase("channel")) label = i; }
        }
        if (label != null) for (Item i : items) if (i.l > label.l && Math.abs(i.y() - label.y()) < h / 20) { Matcher m = Pattern.compile("([0-9]{1,4}).*").matcher(i.label); if (m.matches()) return m.group(1); }
        return null;
    }

    private static final Pattern RISKY = Pattern.compile("\\b(buy|rent|pay|payment|purchase|subscribe|delete|remove|uninstall|reset|erase|format|sign in|sign out|log out|password|install|forget|add account)\\b");
    static boolean risky(String label) { return RISKY.matcher(Words.key(label)).find(); }
    boolean signIn() { String k = Words.key(all); return k.contains("sign in with") || k.contains("saved password"); }
}
