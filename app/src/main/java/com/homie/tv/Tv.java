package com.homie.tv;

import android.content.Context;
import com.tananaev.adblib.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** The link to the TV (Android debugging over Wi-Fi). One command at a time. */
final class Tv {
    private final Context ctx;
    private AdbConnection link;
    private AdbStream presser;
    private Socket sock;
    String ip;

    Tv(Context c) { ctx = c; ip = c.getSharedPreferences("s", 0).getString("ip", ""); }

    void setIp(String v) { close(); ip = v.trim(); ctx.getSharedPreferences("s", 0).edit().putString("ip", ip).apply(); }

    private AdbCrypto keys() throws Exception {
        AdbBase64 b64 = d -> android.util.Base64.encodeToString(d, android.util.Base64.NO_WRAP);
        File a = new File(ctx.getFilesDir(), "tvkey"), b = new File(ctx.getFilesDir(), "tvkey.pub");
        if (a.exists() && b.exists()) return AdbCrypto.loadAdbKeyPair(b64, a, b);
        AdbCrypto c = AdbCrypto.generateAdbKeyPair(b64);
        c.saveAdbKeyPair(a, b);
        return c;
    }

    synchronized void connect() throws Exception {
        if (link != null) return;
        if (ip.isEmpty() || !open(ip, 1500)) {
            String found = search();
            if (found == null) throw new IOException("I can't find the TV. Is it on, and on the same Wi-Fi?");
            setIp(found);
        }
        Socket s = new Socket();
        s.connect(new InetSocketAddress(ip, 5555), 3000);
        s.setTcpNoDelay(true);
        AdbConnection c = AdbConnection.create(s, keys());
        try {
            if (!c.connect(60, TimeUnit.SECONDS, false)) throw new IOException("Press Allow on the TV, then try again.");
        } catch (Exception e) { s.close(); throw e; }
        sock = s; link = c;
    }

    synchronized void close() {
        try { if (link != null) link.close(); } catch (Exception ignored) { }
        try { if (sock != null) sock.close(); } catch (Exception ignored) { }
        link = null; sock = null; presser = null;
    }

    private static boolean open(String host, int ms) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(host, 5555), ms); return true; } catch (IOException e) { return false; }
    }

    private static String search() throws Exception {
        List<String> hosts = new ArrayList<>();
        for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!n.isUp() || n.isLoopback() || !n.getName().startsWith("wlan")) continue;
            for (InetAddress a : Collections.list(n.getInetAddresses()))
                if (a instanceof Inet4Address) {
                    String h = a.getHostAddress(), base = h.substring(0, h.lastIndexOf('.') + 1);
                    for (int i = 1; i < 255; i++) if (!(base + i).equals(h)) hosts.add(base + i);
                }
        }
        ExecutorService pool = Executors.newFixedThreadPool(48);
        try {
            List<Future<String>> f = new ArrayList<>();
            for (String h : hosts) f.add(pool.submit(() -> open(h, 700) ? h : null));
            for (Future<String> x : f) if (x.get() != null) return x.get();
            return null;
        } finally { pool.shutdownNow(); }
    }

    /** Runs a command on the TV and returns what it printed. A dropped link is reopened once. */
    synchronized String sh(String cmd, int seconds) throws Exception {
        for (int attempt = 0; ; attempt++) {
            connect();
            try { return once(cmd, seconds); }
            catch (TimeoutException e) { close(); throw new IOException("The TV took too long to answer."); }
            catch (IOException | IllegalStateException e) { close(); if (attempt > 0) throw e; }
        }
    }

    String sh(String cmd) throws Exception { return sh(cmd, 15); }

    /** Presses keys at once, one after another. Starting "input" takes this TV 1.5 seconds per key, so a small helper stays ready instead. */
    synchronized void keys(int gap, int... codes) throws Exception {
        StringBuilder b = new StringBuilder();
        for (int c : codes) b.append(' ').append(c);
        for (int attempt = 0; attempt < 2; attempt++) {
            connect();
            try {
                if (presser == null) {
                    byte[] jar; try (InputStream in = ctx.getAssets().open("keys.jar")) { jar = new byte[in.available()]; new DataInputStream(in).readFully(jar); }
                    once("echo " + android.util.Base64.encodeToString(jar, android.util.Base64.NO_WRAP) + " | base64 -d > /data/local/tmp/homie-keys.jar", 10);
                    presser = link.open("exec:CLASSPATH=/data/local/tmp/homie-keys.jar app_process / Keys 2>&1");
                    waitFor(presser, "ready", 12);
                }
                presser.write((gap + b.toString() + "\n").getBytes(StandardCharsets.UTF_8), true);
                waitFor(presser, "ok", 5 + gap * codes.length / 1000);
                return;
            } catch (Exception e) { android.util.Log.w("Homie", "key helper: " + e); close(); }
        }
        sh("input keyevent" + b, 30);
    }

    private static void waitFor(AdbStream st, String word, int seconds) throws Exception {
        ExecutorService one = Executors.newSingleThreadExecutor();
        try {
            String got = one.submit(() -> {
                StringBuilder b = new StringBuilder();
                while (b.indexOf(word) < 0 && b.length() < 400) b.append(new String(st.read(), StandardCharsets.UTF_8));
                return b.toString();
            }).get(seconds, TimeUnit.SECONDS);
            if (!got.contains(word)) throw new IOException(got);
        } finally { one.shutdownNow(); }
    }

    /** The app on the TV doesn't allow pictures of its screen, as Netflix does. */
    static final class Hidden extends IOException { Hidden() { super("This app hides its screen from me."); } }

    /** A picture of the TV screen (PNG). */
    synchronized byte[] picture() throws Exception {
        connect();
        // The pause keeps the line open until the last piece has been read.
        AdbStream st = link.open("exec:screencap -p 2>/dev/null || echo HIDDEN; sleep 1");
        ExecutorService one = Executors.newSingleThreadExecutor();
        try {
            byte[] pic = one.submit(() -> {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                while (true) { o.write(st.read()); byte[] b = o.toByteArray(); if (whole(b)) return b; if (b.length < 20 && new String(b, StandardCharsets.UTF_8).startsWith("HIDDEN")) return new byte[0]; }
            }).get(20, TimeUnit.SECONDS);
            if (pic.length == 0) throw new Hidden();
            return pic;
        } catch (Hidden e) { throw e; } catch (Exception e) { close(); throw new IOException("I couldn't look at the TV screen."); }
        finally { one.shutdownNow(); try { st.close(); } catch (Exception ignored) { } }
    }

    /** A PNG ends with the letters IEND and four check bytes. */
    static boolean whole(byte[] b) { int n = b.length - 8; return n > 0 && b[n] == 'I' && b[n + 1] == 'E' && b[n + 2] == 'N' && b[n + 3] == 'D'; }

    private String once(String cmd, int seconds) throws Exception {
        final String end = "__HOMIE_END__";
        AdbStream st = link.open("shell:" + cmd + "; echo " + end);
        ExecutorService one = Executors.newSingleThreadExecutor();
        try {
            return one.submit(() -> {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                while (true) {
                    o.write(st.read());
                    String s = new String(o.toByteArray(), StandardCharsets.UTF_8);
                    int i = s.lastIndexOf(end);
                    if (i >= 0) return s.substring(0, i);
                }
            }).get(seconds, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof IOException ? (IOException) e.getCause() : new IOException(e.getCause());
        } finally { one.shutdownNow(); try { st.close(); } catch (Exception ignored) { } }
    }
}
