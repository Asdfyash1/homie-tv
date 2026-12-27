package com.homie.tv;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

public final class MainActivity extends Activity implements Homie.View {
    private static final String[] TRY = {"Open JioTV and play 1404", "Open YouTube", "సౌండ్ తగ్గించు", "Go back"};
    private Homie homie; private TextView state, tv, lang; private LinearLayout log; private MicView mic; private TextView free; private ScrollView scroll; private View empty, pad; 

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.main);
        homie = Homie.get(this);
        state = findViewById(R.id.state); tv = findViewById(R.id.tv); lang = findViewById(R.id.lang); log = findViewById(R.id.log); mic = findViewById(R.id.mic);
        free = findViewById(R.id.free); scroll = findViewById(R.id.scroll); empty = findViewById(R.id.empty); pad = findViewById(R.id.pad);
        mic.setOnClickListener(v -> { if (homie.inCall) homie.hangUp(); else if (homie.busy) homie.stopAll(); else if (homie.remote.connected() || mayHear()) homie.tapToTalk(); });
        free.setOnClickListener(v -> {
            if (!homie.handsFree && !mayHear()) return;
            Intent i = new Intent(this, HomieService.class);
            boolean on = !homie.handsFree;
            if (on) startForegroundService(i); else stopService(i);
            getSharedPreferences("s", 0).edit().putBoolean("free", on).apply(); free(on);
        });
        tv.setOnClickListener(v -> { tv("Looking for the TV", false); homie.checkTv(); });
        EditText box = findViewById(R.id.box); View send = findViewById(R.id.send);
        send.setOnClickListener(v -> {
            String s = box.getText().toString().trim();
            if (s.isEmpty()) return;
            if (homie.busy) { Toast.makeText(this, "Still working on the last one", Toast.LENGTH_SHORT).show(); return; }
            box.setText(""); findViewById(R.id.type).performClick(); homie.command(s);
        });
        box.setOnEditorActionListener((v, a, e) -> { if (a != EditorInfo.IME_ACTION_SEND && (e == null || e.getAction() != KeyEvent.ACTION_DOWN)) return false; send.performClick(); return true; });
        findViewById(R.id.settings).setOnClickListener(v -> settings());
        lang.setOnClickListener(v -> lang(homie.lang().equals("te-IN") ? "en-IN" : "te-IN")); lang(homie.lang());
        View type = findViewById(R.id.type), typing = findViewById(R.id.typing), chips = findViewById(R.id.chips);
        type.setOnClickListener(v -> {
            boolean show = typing.getVisibility() != View.VISIBLE; // the remote makes room for the keyboard
            typing.setVisibility(show ? View.VISIBLE : View.GONE); pad.setVisibility(show ? View.GONE : View.VISIBLE); chips.setVisibility(show ? View.GONE : View.VISIBLE); type.setSelected(show);
            InputMethodManager k = getSystemService(InputMethodManager.class);
            if (show) { box.requestFocus(); k.showSoftInput(box, 0); } else k.hideSoftInputFromWindow(box.getWindowToken(), 0);
            down();
        });
        LinearLayout tries = findViewById(R.id.tries);
        for (String t : TRY) {
            TextView c = (TextView) getLayoutInflater().inflate(R.layout.chip, tries, false);
            c.setText(t); c.setOnClickListener(v -> { if (!homie.busy) homie.command(t); }); tries.addView(c);
        }
        int[] ids = {R.id.back, R.id.up, R.id.home, R.id.left, R.id.ok, R.id.right, R.id.voldown, R.id.down, R.id.volup, R.id.mute};
        int[] keys = {4, 19, 3, 21, 23, 22, 25, 20, 24, 164};
        for (int i = 0; i < ids.length; i++) { int k = keys[i]; findViewById(ids[i]).setOnClickListener(v -> key(k)); }
        test(getIntent()); if (b == null) shared(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); test(i); shared(i); }
    /** "Share > Homie TV" in the YouTube app. Only YouTube links, so other apps can't send commands this way. */
    private void shared(Intent i) {
        String t = i == null || !Intent.ACTION_SEND.equals(i.getAction()) ? null : i.getStringExtra(Intent.EXTRA_TEXT);
        if (t == null) return;
        i.setAction(Intent.ACTION_MAIN);
        String id = Tube.link(t);
        if (id == null) Toast.makeText(this, "Homie can only play YouTube links", Toast.LENGTH_LONG).show(); else homie.command("https://youtu.be/" + id);
    }

    private void test(Intent i) { if (i != null && i.hasExtra("selftest")) homie.selfTest(i.getStringExtra("selftest")); }

    private void key(int k) { new Thread(() -> { try { homie.pilot.keys(k, 1); } catch (Exception e) { homie.line(e.getMessage(), true); } }).start(); }

    private void lang(String l) { homie.setLang(l); boolean t = l.equals("te-IN"); lang.setText(t ? "తెలుగు" : "English"); lang.setContentDescription(t ? "Listening for Telugu. Change to English" : "Listening for English. Change to Telugu"); }

    private void free(boolean on) { free.setSelected(on); free.setContentDescription(on ? "Hey Homie is on" : "Hey Homie is off"); }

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
        EditText token = v.findViewById(R.id.token); TextView telegram = v.findViewById(R.id.telegram); CheckBox everyone = v.findViewById(R.id.everyone);
        boolean on = homie.bot.set();
        if (on) token.setHint("Saved on this phone");
        telegram.setText(on ? homie.bot.state + ". " + (homie.bot.everyone() ? "Open to every account." : "People linked: " + homie.bot.people() + ".") : "Make a bot with @BotFather in Telegram and paste its token here.");
        everyone.setChecked(homie.bot.everyone());
        v.findViewById(R.id.tgkeys).setVisibility(on ? View.VISIBLE : View.GONE);
        AlertDialog[] me = new AlertDialog[1];
        v.findViewById(R.id.link).setOnClickListener(x -> { me[0].dismiss(); link(); });
        v.findViewById(R.id.tgoff).setOnClickListener(x -> { me[0].dismiss(); stopService(new Intent(this, BotService.class)); homie.bot.setToken(""); Toast.makeText(this, "Telegram is off", Toast.LENGTH_SHORT).show(); });
        me[0] = new AlertDialog.Builder(this).setTitle("Settings").setView(v).setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
            s.edit().putString("channels", ch.getText().toString()).apply();
            String t = token.getText().toString().trim();
            if (!t.isEmpty() && !Bot.looksRight(t)) Toast.makeText(this, "That doesn't look like a bot token", Toast.LENGTH_LONG).show();
            else if (!t.isEmpty()) { homie.bot.setToken(t); homie.bot.everyone(everyone.isChecked()); BotService.start(this); awake(); if (!everyone.isChecked()) link(); }
            else homie.bot.everyone(everyone.isChecked());
            String x = ip.getText().toString().trim();
            if (!x.equals(homie.tv.ip)) new Thread(() -> { homie.tv.setIp(x); homie.checkTv(); }).start();
        }).create();
        me[0].show();
    }

    private void link() {
        new AlertDialog.Builder(this).setTitle("Your code: " + homie.bot.openDoor()).setMessage("Open your bot in Telegram and send it this code within 10 minutes. After that it does what you write.").setPositiveButton("OK", null).show();
    }

    /** Android asks the user whether Homie may keep listening while the phone sleeps. */
    private void awake() {
        if (getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) return;
        try { startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + getPackageName()))); } catch (ActivityNotFoundException ignored) { }
    }

    @Override protected void onResume() {
        super.onResume(); homie.view = this; BotService.start(this);
        if (Models.missing(this) > 0 && !homie.fetching) new AlertDialog.Builder(this).setTitle("Download Homie's models?")
                .setMessage(String.format(Locale.US, "Homie understands you on this phone, so it needs %.2f GB once. Use Wi-Fi and keep Homie open. If it stops, it carries on next time.", Models.missing(this) / 1e9))
                .setPositiveButton("Download", (d, w) -> { getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); homie.fetchModels(); }).setNegativeButton("Later", null).show();
        if (!homie.handsFree && Models.missing(this) == 0 && getSharedPreferences("s", 0).getBoolean("free", true) && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) { startForegroundService(new Intent(this, HomieService.class)); free(true); }
        else free(homie.handsFree); state(homie.now); tv(homie.tvState, homie.tvOk);
        log.removeAllViews();
        synchronized (homie.story) { for (String[] s : homie.story) row(s[0], s[1]); }
        if (!homie.tvOk) homie.checkTv();
    }
    @Override protected void onStop() { super.onStop(); if (homie.view == this) homie.view = null; }

    private void row(String kind, String s) {
        TextView t = (TextView) getLayoutInflater().inflate(kind.equals("me") ? R.layout.said : R.layout.did, log, false);
        t.setText(s);
        if (!kind.equals("me")) {
            t.setCompoundDrawablesRelativeWithIntrinsicBounds(kind.equals("bad") ? R.drawable.ic_warn : R.drawable.ic_tick, 0, 0, 0);
            if (kind.equals("bad")) t.setTextColor(getColor(R.color.live));
        }
        log.addView(t); empty.setVisibility(View.GONE); down();
    }
    private void down() { scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN)); }

    @Override public void state(String s) {
        boolean ears = s.equals("Listening");
        mic.mode(ears, homie.busy, homie.inCall);
        findViewById(R.id.chips).setVisibility(homie.inCall || pad.getVisibility() != View.VISIBLE ? View.GONE : View.VISIBLE);
        state.setText(!s.equals("Ready") && !s.startsWith("Say ") ? homie.inCall && ears ? "Go on, I'm listening" : s : homie.handsFree ? "Say Hey Homie, or tap to call" : "Tap to call"); state.setTextColor(getColor(R.color.soft));
    }
    @Override public void tv(String s, boolean ok) { tv.setText(s); tv.setCompoundDrawablesRelativeWithIntrinsicBounds(ok ? R.drawable.dot_on : R.drawable.dot_off, 0, 0, 0); }
    @Override public void hearing(String s) { if (!s.isEmpty()) { state.setText(s); state.setTextColor(getColor(R.color.text)); } }
    @Override public void heard(String s) { row("me", s); }
    @Override public void line(String s, boolean bad) { row(bad ? "bad" : "ok", s); }
    @Override public void level(float v) { mic.level(v); }
    @Override public void ask(String q, Consumer<Boolean> done) {
        if (isFinishing()) { done.accept(false); return; }
        new AlertDialog.Builder(this).setMessage(q).setPositiveButton("Yes, do it", (d, w) -> done.accept(true)).setNegativeButton("No", (d, w) -> done.accept(false)).setOnCancelListener(d -> done.accept(false)).show();
    }
}
