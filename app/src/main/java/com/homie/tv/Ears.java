package com.homie.tv;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Microphone and speech-to-text (Shruti), all on this phone. */
final class Ears {
    interface Level { void at(float v); }
    static final int RATE = 16000, CHUNK = 800; // 50 ms
    private final Context ctx;
    volatile boolean run, poke; // poke: stop waiting, the mic button was tapped

    Ears(Context c) { ctx = c; }

    File model() { return new File(ctx.getExternalFilesDir(null), "shruti.cact"); }

    /** Waits for one spoken sentence. Returns null if nobody spoke or it was stopped. */
    @SuppressLint("MissingPermission")
    short[] sentence(AudioRecord mic, int waitMs, Level level) {
        short[] buf = new short[CHUNK], all = new short[RATE * 11];
        short[] pre = new short[CHUNK * 8]; // keeps the 0.4 s before speech was noticed
        int n = 0, quiet = 0, loud = 0; double floor = 0; boolean on = false;
        for (int t = 0; run && !poke; t += 50) {
            int got = 0;
            while (got < CHUNK) { int r = mic.read(buf, got, CHUNK - got); if (r <= 0) return null; got += r; }
            double sum = 0; for (short v : buf) sum += v * (double) v;
            double rms = Math.sqrt(sum / CHUNK);
            if (level != null) level.at((float) Math.min(1, rms / 4000));
            if (t == 0) floor = Math.min(rms, 600);
            double gate = Math.max(220, floor * 2.2);
            if (!on) {
                System.arraycopy(pre, CHUNK, pre, 0, pre.length - CHUNK); System.arraycopy(buf, 0, pre, pre.length - CHUNK, CHUNK);
                floor += (rms - floor) * (rms < floor ? .3 : .03);
                loud = rms > gate ? loud + 1 : 0;
                if (loud >= 3) { on = true; System.arraycopy(pre, 0, all, 0, pre.length); n = pre.length; }
                else if (waitMs > 0 && t > waitMs) return null;
            } else {
                System.arraycopy(buf, 0, all, n, CHUNK); n += CHUNK;
                quiet = rms < gate ? quiet + 1 : 0;
                if (quiet >= 16 || n + CHUNK > all.length) return java.util.Arrays.copyOf(all, n);
            }
        }
        return null;
    }

    @SuppressLint("MissingPermission")
    static AudioRecord mic() throws IOException {
        int size = Math.max(AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), RATE * 4);
        AudioRecord m = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size);
        if (m.getState() != AudioRecord.STATE_INITIALIZED) { m.release(); throw new IOException("I can't use the microphone."); }
        m.startRecording();
        return m;
    }

    String write(short[] pcm) throws Exception {
        File wav = new File(ctx.getCacheDir(), "say.wav");
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + pcm.length * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(pcm.length * 2);
        for (short v : pcm) b.putShort(v);
        try (FileOutputStream o = new FileOutputStream(wav)) { o.write(b.array()); }
        try { return hear(wav); } finally { wav.delete(); }
    }

    String hear(File wav) throws Exception {
        if (!model().exists()) throw new IOException("The speech model isn't on this phone yet.");
        File out = new File(ctx.getCacheDir(), "heard.txt");
        Process p = new ProcessBuilder(ctx.getApplicationInfo().nativeLibraryDir + "/libhomie_stt.so", "--model", model().getPath(), "--audio", wav.getPath())
                .redirectInput(new File("/dev/null")).redirectError(new File("/dev/null")).redirectOutput(out).start();
        if (!p.waitFor(20, TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IOException("Speech took too long."); }
        try (InputStream in = new FileInputStream(out)) {
            byte[] b = new byte[(int) out.length()]; new DataInputStream(in).readFully(b);
            String s = new String(b, StandardCharsets.UTF_8); int a = s.indexOf('{'), z = s.lastIndexOf('}');
            if (a < 0) throw new IOException("Speech didn't work (" + p.exitValue() + ").");
            return new JSONObject(s.substring(a, z + 1)).optString("text").trim();
        } finally { out.delete(); }
    }
}
