package com.homie.tv;

import android.graphics.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Reads a picture of the TV, for apps like YouTube that don't describe their screen. All on this phone. */
final class Eyes {
    private TextRecognizer reader;

    Screen read(byte[] png) throws Exception {
        Bitmap b = BitmapFactory.decodeByteArray(png, 0, png.length);
        if (b == null) return new Screen();
        if (reader == null) reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        Text t = Tasks.await(reader.process(InputImage.fromBitmap(b, 0)), 15, TimeUnit.SECONDS);
        Screen s = new Screen(); s.seen = true; s.h = b.getHeight();
        StringBuilder all = new StringBuilder();
        for (Text.TextBlock k : t.getTextBlocks()) {
            if (k.getLines().size() > 1) add(s, k.getText().replace('\n', ' '), k.getBoundingBox());
            for (Text.Line l : k.getLines()) { add(s, l.getText(), l.getBoundingBox()); all.append(l.getText()).append('\n'); }
        }
        s.all = all.toString();
        int w = b.getWidth(), h = b.getHeight(); int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (Screen.Item i : s.items) i.lit = lit(px, w, h, i.l, i.t, i.r, i.b);
        int[] f = focus(px, w, h);
        if (f != null) { s.focus = new Screen.Item(); s.focus.label = ""; s.focus.l = f[0]; s.focus.t = f[1]; s.focus.r = f[2]; s.focus.b = f[3]; }
        boolean panel = f != null && f[3] - f[1] > h / 8 && share(px, w, f) > .55; // a frame is mostly picture, a QR code mostly white
        Screen.Item one = null; int count = 0;
        for (Screen.Item i : s.items) if (i.lit && (one == null || i.t >= one.b || i.b <= one.t || i.l >= one.r || i.r <= one.l)) { one = i; count++; }
        // One white button and no frame: that button is the selected thing.
        if (panel) s.focus = null;
        if (count == 1 && s.focus == null) s.focus = one;
        return s;
    }

    /** How much of a box is white. */
    static double share(int[] px, int w, int[] f) {
        int hit = 0, all = 0;
        for (int y = f[1]; y < f[3]; y += 2) for (int x = f[0]; x < Math.min(w, f[2]); x += 2) { all++; if (white(px[y * w + x])) hit++; }
        return all == 0 ? 0 : hit / (double) all;
    }

    private static void add(Screen s, String label, Rect r) {
        if (r == null || label.trim().isEmpty()) return;
        Screen.Item i = new Screen.Item();
        i.label = label.trim(); i.l = r.left; i.t = r.top; i.r = r.right; i.b = r.bottom; i.clickable = true;
        s.items.add(i);
    }

    /** Dark words on a white button? Looks at the start of the words, as a counter may follow in its own colour. */
    static boolean lit(int[] px, int w, int h, int l, int t, int r, int b) {
        int hit = 0, all = 0; r = Math.min(r, l + (b - t) * 2);
        for (int y = Math.max(0, t); y < Math.min(h, b); y++) for (int x = Math.max(0, l); x < Math.min(w, r); x++) { int p = px[y * w + x]; all++; if ((p >> 16 & 255) > 200 && (p >> 8 & 255) > 200 && (p & 255) > 200) hit++; }
        return all > 0 && hit > all * .5;
    }

    private static boolean white(int p) { return (p >> 16 & 255) > 225 && (p >> 8 & 255) > 225 && (p & 255) > 225; }

    /** The selected thing on a TV screen has a white frame or is a white button. Returns {left, top, right, bottom} or null. */
    static int[] focus(int[] px, int w, int h) {
        List<int[]> runs = new ArrayList<>(); // y, from, to
        for (int y = 0; y < h; y++)
            for (int x = 0, from = -1; x <= w; x++) {
                boolean on = x < w && white(px[y * w + x]);
                if (on && from < 0) from = x;
                if (!on && from >= 0) { if (x - from > 50 && x - from < w * .9) runs.add(new int[]{y, from, x}); from = -1; }
            }
        int[] best = null; int area = 0;
        for (int i = 0; i < runs.size(); i++) {
            int[] a = runs.get(i);
            if (i > 0 && above(runs, i)) continue; // only the first line of a thick edge
            for (int j = runs.size() - 1; j > i; j--) {
                int[] b = runs.get(j); int tall = b[0] - a[0];
                if (tall < 24 || tall > h * .8 || Math.abs(a[1] - b[1]) > 14 || Math.abs(a[2] - b[2]) > 14) continue;
                int size = tall * (a[2] - a[1]);
                if (size <= area || !side(px, w, a[0], b[0], Math.min(a[1], b[1]), -1) || !side(px, w, a[0], b[0], Math.max(a[2], b[2]) - 1, 1)) continue;
                area = size; best = new int[]{Math.min(a[1], b[1]), a[0], Math.max(a[2], b[2]), b[0]};
            }
        }
        return best;
    }

    private static boolean above(List<int[]> runs, int i) {
        int[] a = runs.get(i);
        for (int j = i - 1; j >= 0 && runs.get(j)[0] >= a[0] - 1; j--) { int[] b = runs.get(j); if (b[0] == a[0] - 1 && Math.abs(b[1] - a[1]) < 4 && Math.abs(b[2] - a[2]) < 4) return true; }
        return false;
    }

    /** Is there a white line down this side? Round corners put it a little outside the top edge. */
    private static boolean side(int[] px, int w, int t, int b, int x0, int out) {
        for (int d = -4; d <= 20; d++) {
            int x = x0 + d * out, hit = 0;
            if (x < 0 || x >= w) continue;
            for (int y = t; y <= b; y++) if (white(px[y * w + x])) hit++;
            if (hit > (b - t) * .65) return true;
        }
        return false;
    }
}
