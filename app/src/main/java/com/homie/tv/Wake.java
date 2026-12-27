package com.homie.tv;

import android.content.Context;
import android.media.AudioRecord;
import com.k2fsa.sherpa.onnx.*;

/** Listens for "Hey Homie" and nothing else, on this phone. The audio is never kept or sent. */
final class Wake {
    private KeywordSpotter spotter;
    private final Context ctx;

    Wake(Context c) { ctx = c; }

    private synchronized KeywordSpotter spotter() {
        if (spotter != null) return spotter;
        OnlineTransducerModelConfig t = new OnlineTransducerModelConfig();
        t.setEncoder("wake/encoder.onnx"); t.setDecoder("wake/decoder.onnx"); t.setJoiner("wake/joiner.onnx");
        OnlineModelConfig m = new OnlineModelConfig();
        m.setTransducer(t); m.setTokens("wake/tokens.txt"); m.setNumThreads(1);
        KeywordSpotterConfig c = new KeywordSpotterConfig();
        c.setModelConfig(m); c.setKeywordsFile("wake/keywords.txt");
        return spotter = new KeywordSpotter(ctx.getAssets(), c);
    }

    /** Waits until the wake words are said. False when it was told to stop. */
    boolean heard(AudioRecord mic, Ears ears, Ears.Level level) {
        KeywordSpotter k = spotter(); OnlineStream s = k.createStream("");
        short[] buf = new short[1600]; float[] f = new float[1600];
        try {
            while (ears.run && !ears.poke) {
                int got = 0;
                while (got < buf.length) { int r = mic.read(buf, got, buf.length - got); if (r <= 0) return false; got += r; }
                double sum = 0;
                for (int i = 0; i < got; i++) { f[i] = buf[i] / 32768f; sum += f[i] * f[i]; }
                level.at((float) Math.min(1, Math.sqrt(sum / got) * 8));
                if (feed(k, s, f)) return true;
            }
            return false;
        } finally { s.release(); }
    }

    private static boolean feed(KeywordSpotter k, OnlineStream s, float[] f) {
        s.acceptWaveform(f, Ears.RATE);
        while (k.isReady(s)) { k.decode(s); if (!k.getResult(s).getKeyword().isEmpty()) return true; }
        return false;
    }

    /** For checking with a recording: a 16 kHz mono WAV. */
    boolean inWav(byte[] wav) {
        KeywordSpotter k = spotter(); OnlineStream s = k.createStream("");
        float[] f = new float[(wav.length - 44) / 2 + 8000];
        for (int i = 0; i < f.length - 8000; i++) f[i] = (short) (wav[44 + 2 * i] & 255 | wav[45 + 2 * i] << 8) / 32768f;
        try { return feed(k, s, f); } finally { s.release(); }
    }
}
