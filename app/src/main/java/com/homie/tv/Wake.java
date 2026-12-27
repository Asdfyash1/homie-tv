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

    /** One microphone: quiet, far voices are made louder before listening. */
    private static final class Ear {
        final OnlineStream s; private double peak = .02;
        Ear(KeywordSpotter k) { s = k.createStream(""); }
        float[] louder(short[] pcm) {
            float[] f = new float[pcm.length]; double p = 0;
            for (int i = 0; i < f.length; i++) { f[i] = pcm[i] / 32768f; p = Math.max(p, Math.abs(f[i])); }
            peak = Math.max(p, peak * .93);
            float g = (float) Math.min(30, .5 / Math.max(peak, .004));
            for (int i = 0; i < f.length; i++) f[i] = Math.max(-1, Math.min(1, f[i] * g));
            return f;
        }
    }

    /** Waits for the wake words on this phone's microphone and the other phone's. 0: told to stop, 1: heard here, 2: heard there. */
    int heard(AudioRecord mic, Remote remote, Ears ears, Ears.Level level) {
        KeywordSpotter k = spotter(); Ear here = new Ear(k), there = new Ear(k); short[] buf = new short[1600];
        try {
            while (ears.run && !ears.poke) {
                int got = 0;
                while (got < buf.length) { int r = mic.read(buf, got, buf.length - got); if (r <= 0) return 0; got += r; }
                double sum = 0; for (short v : buf) sum += v * (double) v;
                level.at((float) Math.min(1, Math.sqrt(sum / got) / 4000));
                if (feed(k, here.s, here.louder(buf))) return remote.connected() ? 2 : 1;
                remote.overhear(true);
                for (short[] p; (p = remote.air.poll()) != null; ) if (feed(k, there.s, there.louder(p))) return 2;
            }
            return 0;
        } finally { here.s.release(); there.s.release(); }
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
