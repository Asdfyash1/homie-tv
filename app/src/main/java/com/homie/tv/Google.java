package com.homie.tv;

import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Google's speech service on this phone. It listens for one command and gives back its best guesses. */
final class Google {
    /** Google can't listen right now (no internet, not installed); the offline model takes over. */
    static final class Away extends Exception { Away(String m) { super(m); } }

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile SpeechRecognizer now;

    Google(Context c) { ctx = c; }

    /** Blocks until the sentence is over. An empty list means nobody spoke. */
    List<String> listen(String lang, Consumer<String> words, Ears.Level level) throws Exception {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) throw new Away("Google speech isn't on this phone.");
        CompletableFuture<List<String>> done = new CompletableFuture<>();
        ui.post(() -> {
            try {
                SpeechRecognizer r = SpeechRecognizer.createSpeechRecognizer(ctx);
                now = r;
                r.setRecognitionListener(new RecognitionListener() {
                    private List<String> texts(Bundle b) { List<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); return l == null ? new ArrayList<>() : l; }
                    @Override public void onResults(Bundle b) { done.complete(texts(b)); }
                    @Override public void onPartialResults(Bundle b) { List<String> l = texts(b); if (!l.isEmpty() && !l.get(0).isEmpty()) words.accept(l.get(0)); }
                    @Override public void onError(int e) {
                        if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) done.complete(new ArrayList<>());
                        else done.completeExceptionally(new Away(e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ? "Allow the microphone for Speech Services by Google." : "Google speech isn't available (" + e + ")."));
                    }
                    @Override public void onRmsChanged(float db) { level.at(Math.max(0, Math.min(1, (db + 2) / 12))); }
                    @Override public void onReadyForSpeech(Bundle b) { }
                    @Override public void onBeginningOfSpeech() { }
                    @Override public void onBufferReceived(byte[] b) { }
                    @Override public void onEndOfSpeech() { }
                    @Override public void onEvent(int t, Bundle b) { }
                });
                r.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
                        .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.getPackageName())
                        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5));
            } catch (Exception e) { done.completeExceptionally(new Away("Google speech didn't start.")); }
        });
        try { return done.get(25, TimeUnit.SECONDS); }
        catch (TimeoutException e) { throw new Away("Google speech took too long."); }
        catch (ExecutionException e) { throw e.getCause() instanceof Away ? (Away) e.getCause() : e; }
        finally { ui.post(() -> { SpeechRecognizer r = now; now = null; if (r != null) r.destroy(); }); }
    }

    boolean listening() { return now != null; }

    /** Stop listening and use what was said so far. */
    void finish() { ui.post(() -> { SpeechRecognizer r = now; if (r != null) r.stopListening(); }); }
}
