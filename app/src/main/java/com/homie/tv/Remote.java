package com.homie.tv;

import android.net.*;
import android.util.Base64;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * The microphone of the phone that is controlling this one. UmiReach connects to this socket over debugging.
 * One line per message, text as base64. To UmiReach: "L en-IN" listen, "S" stop.
 * From UmiReach: "A" listening now, "P" words so far, "V" loudness 0-100, "F" final guesses (one per line), "E" problem to show.
 */
final class Remote {
    /** The other phone didn't answer; use this phone's microphone. */
    static final class Gone extends Exception { }
    /** The other phone has something to tell the user. */
    static final class Told extends Exception { Told(String m) { super(m); } }

    private volatile LocalSocket link;
    private final BlockingQueue<String> in = new LinkedBlockingQueue<>();
    private volatile boolean listening;

    Remote() {
        Thread t = new Thread(() -> {
            try {
                LocalServerSocket door = new LocalServerSocket("homie_mic");
                while (true) {
                    LocalSocket s = door.accept();
                    int uid = s.getPeerCredentials().getUid();
                    if (uid != 0 && uid != 2000) { s.close(); continue; } // only the debugging service may connect, not other apps
                    LocalSocket old = link; link = s;
                    if (old != null) try { old.close(); } catch (IOException ignored) { }
                    Thread r = new Thread(() -> read(s), "remote-in"); r.setDaemon(true); r.start();
                    android.util.Log.i("Homie", "remote mic connected");
                }
            } catch (IOException e) { android.util.Log.w("Homie", "remote mic off: " + e.getMessage()); }
        }, "remote");
        t.setDaemon(true); t.start();
    }

    /** Sound from the other phone while it waits for "Hey Homie". */
    final BlockingQueue<short[]> air = new ArrayBlockingQueue<>(30);
    private volatile LocalSocket asked;

    /** Asks the other phone to send its sound, or to stop. Safe to call again and again. */
    void overhear(boolean on) {
        LocalSocket s = link;
        if (on ? s == null || s == asked : asked == null) return;
        try { send(on ? "W 1" : "W 0"); asked = on ? s : null; } catch (Gone e) { asked = null; }
        air.clear();
    }

    private void hear(String b64) {
        try {
            byte[] b = Base64.decode(b64, Base64.NO_WRAP); short[] p = new short[b.length / 2];
            java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(p);
            if (!air.offer(p)) { air.poll(); air.offer(p); }
        } catch (IllegalArgumentException ignored) { }
    }

    boolean connected() { return link != null; }
    boolean listening() { return listening; }

    private void read(LocalSocket s) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            for (String l; (l = r.readLine()) != null; ) if (s == link && l.length() < 8000) { if (l.startsWith("M ")) hear(l.substring(2)); else in.offer(l); }
        } catch (IOException ignored) { }
        if (link == s) { link = null; in.offer("X"); android.util.Log.i("Homie", "remote mic left"); }
        try { s.close(); } catch (IOException ignored) { }
    }

    private void send(String l) throws Gone {
        LocalSocket s = link;
        if (s == null) throw new Gone();
        try { s.getOutputStream().write((l + "\n").getBytes(StandardCharsets.UTF_8)); s.getOutputStream().flush(); }
        catch (IOException e) { throw new Gone(); }
    }

    private static String text(String l) throws Gone {
        try { return l.length() < 3 ? "" : new String(Base64.decode(l.substring(2), Base64.NO_WRAP), StandardCharsets.UTF_8); }
        catch (IllegalArgumentException e) { throw new Gone(); }
    }

    List<String> listen(String lang, Consumer<String> words, Ears.Level level) throws Exception {
        in.clear(); asked = null; // the other phone stops sending sound while it listens
        listening = true;
        try {
            send("L " + lang);
            boolean here = false;
            long end = android.os.SystemClock.elapsedRealtime() + 30000;
            while (true) {
                long left = here ? end - android.os.SystemClock.elapsedRealtime() : 2500;
                String l = left <= 0 ? null : in.poll(left, TimeUnit.MILLISECONDS);
                if (l == null || l.isEmpty() || l.equals("X")) throw new Gone();
                switch (l.charAt(0)) {
                    case 'A': here = true; break;
                    case 'P': words.accept(text(l)); break;
                    case 'V': try { level.at(Integer.parseInt(l.substring(2).trim()) / 100f); } catch (RuntimeException ignored) { } break;
                    case 'F': { String t = text(l); return t.isEmpty() ? new ArrayList<>() : Arrays.asList(t.split("\n")); }
                    case 'E': throw new Told(text(l));
                    default:
                }
            }
        } finally { listening = false; }
    }

    void finish() { new Thread(() -> { try { send("S"); } catch (Gone ignored) { } }).start(); }
}
