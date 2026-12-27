package com.homie.tv;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.function.Consumer;

/** Gets the language models onto this phone. A stopped download carries on where it was, and every file is checked. */
final class Models {
    // name, size, sha256, address
    static final String[][] ALL = {
            {"tv.gguf", "811846624", "2405f4ccdb5be53dbcc11f0e9d51db6eaa3368462bd8e063a04ce294b9c1aa50", "https://github.com/Asdfyash1/homie-tv/releases/download/model-round3/tv.gguf"},
            {"smart.gguf", "1214873856", "cd70221bebaee0503e0f6717e174250cd7825aa88438b3aabec9ad55731d9bb1", "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/main/Qwen3.5-2B-Q4_0.gguf"},
            {"shruti.cact", "29742633", "197166720f32163bc2102ebf9dc0374d51ec9928175649071da92d943cca0d9e", "https://huggingface.co/udgamlabs/shruti-telugu/resolve/main/shruti-telugu.cact"}};

    /** Bytes still to download; 0 when everything is here. */
    static long missing(Context c) {
        long n = 0; File d = c.getExternalFilesDir(null);
        for (String[] m : ALL) if (!new File(d, m[0]).exists()) n += Math.max(1, Long.parseLong(m[1]) - new File(d, m[0] + ".part").length());
        return n;
    }

    /** Blocks until all models are here. progress gets a short text about once a second. */
    static void fetch(Context c, Consumer<String> progress) throws Exception {
        File d = c.getExternalFilesDir(null);
        if (d.getUsableSpace() < missing(c) + 300_000_000L) throw new IOException("The phone needs " + (missing(c) / 100_000_000L + 4) / 10.0 + " GB of free space.");
        for (int i = 0; i < ALL.length; i++) {
            File done = new File(d, ALL[i][0]), part = new File(d, ALL[i][0] + ".part"); long size = Long.parseLong(ALL[i][1]);
            if (done.exists()) continue;
            String which = "Model " + (i + 1) + " of " + ALL.length + ": ";
            for (int failed = 0; part.length() != size; ) {
                if (part.length() > size && !part.delete()) throw new IOException("I can't write to the phone's storage.");
                long before = part.length();
                try { more(ALL[i][3], part, size, p -> progress.accept(which + p + "%")); }
                catch (IOException e) {
                    failed = part.length() > before ? 0 : failed + 1;
                    if (failed > 4) throw new IOException("The download stopped. Check the internet and open Homie again; it carries on from here.");
                    Thread.sleep(3000);
                }
            }
            progress.accept(which + "checking");
            if (!sha(part).equals(ALL[i][2])) { part.delete(); throw new IOException("The download was damaged. Open Homie again to retry."); }
            if (!part.renameTo(done)) throw new IOException("I can't write to the phone's storage.");
        }
    }

    private static void more(String from, File part, long size, Consumer<Integer> percent) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(from).openConnection();
        try {
            h.setConnectTimeout(15000); h.setReadTimeout(30000);
            long have = part.length();
            if (have > 0) h.setRequestProperty("Range", "bytes=" + have + "-");
            int code = h.getResponseCode();
            if (code != 200 && code != 206) throw new IOException("The server said " + code);
            try (InputStream in = h.getInputStream(); FileOutputStream out = new FileOutputStream(part, code == 206)) {
                if (code == 200) have = 0;
                byte[] b = new byte[1 << 16]; long told = 0;
                for (int k; (k = in.read(b)) > 0; ) {
                    out.write(b, 0, k); have += k;
                    if (System.nanoTime() - told > 1_000_000_000L) { told = System.nanoTime(); percent.accept((int) (have * 100 / size)); }
                }
            }
        } finally { h.disconnect(); }
    }

    static String sha(File f) throws Exception {
        MessageDigest m = MessageDigest.getInstance("SHA-256"); byte[] b = new byte[1 << 16]; StringBuilder s = new StringBuilder();
        try (InputStream in = new FileInputStream(f)) { for (int k; (k = in.read(b)) > 0; ) m.update(b, 0, k); }
        for (byte x : m.digest()) s.append(String.format("%02x", x));
        return s.toString();
    }
}
