package com.homie.tv;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

public final class MainActivity extends Activity implements Homie.View {
    private Homie homie; private TextView state, heard; private LinearLayout log; private View mic; private Switch free; private ScrollView scroll;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.main);
        homie = Homie.get(this);
        state = findViewById(R.id.state); heard = findViewById(R.id.heard); log = findViewById(R.id.log); mic = findViewById(R.id.mic); free = findViewById(R.id.free); scroll = findViewById(R.id.scroll);
        mic.setOnClickListener(v -> { if (homie.busy) homie.stopAll(); else if (mayHear()) homie.tapToTalk(); });
        free.setOnClickListener(v -> {
            if (free.isChecked() && !mayHear()) { free.setChecked(false); return; }
            Intent i = new Intent(this, HomieService.class);
            if (free.isChecked()) startForegroundService(i); else stopService(i);
        });
        EditText box = findViewById(R.id.box);
        box.setOnEditorActionListener((v, a, e) -> {
            if (a != EditorInfo.IME_ACTION_SEND && (e == null || e.getAction() != KeyEvent.ACTION_DOWN)) return false;
            String s = box.getText().toString(); box.setText(""); getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(box.getWindowToken(), 0); if (!homie.busy) homie.command(s); return true;
        });
        findViewById(R.id.settings).setOnClickListener(v -> settings());
        Button lang = findViewById(R.id.lang);
        lang.setText(homie.lang().equals("te-IN") ? "తెలుగు" : "English");
        lang.setOnClickListener(v -> { boolean te = !homie.lang().equals("te-IN"); homie.setLang(te ? "te-IN" : "en-IN"); lang.setText(te ? "తెలుగు" : "English"); });
        int[] ids = {R.id.back, R.id.up, R.id.home, R.id.left, R.id.ok, R.id.right, R.id.voldown, R.id.down, R.id.volup};
        int[] keys = {4, 19, 3, 21, 23, 22, 25, 20, 24};
        for (int i = 0; i < ids.length; i++) { int k = keys[i]; findViewById(ids[i]).setOnClickListener(v -> key(k)); }
        test(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); test(i); }
    private void test(Intent i) {
        if (i == null) return;
        if (i.hasExtra("selftest")) homie.selfTest(i.getStringExtra("selftest"));
        // Extra "b64": Google's guesses from the other phone, one per line, as URL-safe base64.
        if (i.getComponent() != null && i.getComponent().getClassName().endsWith(".Say") && i.hasExtra("b64")) {
            try {
                String t = new String(android.util.Base64.decode(i.getStringExtra("b64"), android.util.Base64.URL_SAFE), java.nio.charset.StandardCharsets.UTF_8);
                i.removeExtra("b64");
                homie.view = this;
                if (!t.trim().isEmpty() && t.length() < 2000 && !homie.busy) homie.command(Words.best(Arrays.asList(t.split("\n"))));
            } catch (IllegalArgumentException e) { line("I couldn't read that.", true); }
        }
    }

    private void key(int k) { new Thread(() -> { try { homie.pilot.keys(k, 1); } catch (Exception e) { homie.line(e.getMessage(), true); } }).start(); }

    private boolean mayHear() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) return true;
        List<String> p = new ArrayList<>(List.of(Manifest.permission.RECORD_AUDIO));
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS);
        requestPermissions(p.toArray(new String[0]), 1);
        return false;
    }

    private void settings() {
        View v = getLayoutInflater().inflate(R.layout.settings, null);
        EditText ip = v.findViewById(R.id.ip), ch = v.findViewById(R.id.channels);
        SharedPreferences s = getSharedPreferences("s", 0);
        ip.setText(homie.tv.ip); ch.setText(s.getString("channels", Pilot.CHANNELS));
        new AlertDialog.Builder(this).setTitle("Settings").setView(v).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            s.edit().putString("channels", ch.getText().toString()).apply();
            String x = ip.getText().toString().trim();
            if (!x.equals(homie.tv.ip)) new Thread(() -> homie.tv.setIp(x)).start();
        }).show();
    }

    @Override protected void onResume() { super.onResume(); homie.view = this; free.setChecked(homie.handsFree); }
    @Override protected void onStop() { super.onStop(); if (homie.view == this) homie.view = null; }

    @Override public void state(String s) { state.setText(s); mic.setBackgroundResource(s.equals("Listening") || homie.busy ? R.drawable.mic_on : R.drawable.mic); }
    @Override public void heard(String s) { heard.setText(s); log.removeAllViews(); }
    @Override public void line(String s, boolean bad) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(16); t.setTextColor(bad ? Color.parseColor("#FF9A8F") : Color.parseColor("#B8C4CE")); t.setPadding(0, 8, 0, 8);
        log.addView(t); scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }
    @Override public void level(float v) { float s = 1 + v * .18f; mic.animate().scaleX(s).scaleY(s).setDuration(60).start(); }
    @Override public void ask(String q, Consumer<Boolean> done) {
        if (isFinishing()) { done.accept(false); return; }
        new AlertDialog.Builder(this).setMessage(q).setPositiveButton("Yes, do it", (d, w) -> done.accept(true)).setNegativeButton("No", (d, w) -> done.accept(false)).setOnCancelListener(d -> done.accept(false)).show();
    }
}
