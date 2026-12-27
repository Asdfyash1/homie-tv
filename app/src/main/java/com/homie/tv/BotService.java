package com.homie.tv;

import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;

/** Keeps the Telegram bot listening while the phone is locked, and starts it again after a restart or an update. */
public final class BotService extends Service {
    private static final long EVERY = 4 * 60000;
    private ConnectivityManager.NetworkCallback net;

    static void start(Context c) { if (Homie.get(c).bot.set()) c.startForegroundService(new Intent(c, BotService.class)); }

    @Override public int onStartCommand(Intent i, int f, int id) {
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("telegram", "Telegram commands", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        startForeground(2, new Notification.Builder(this, "telegram").setSmallIcon(R.drawable.icon).setContentTitle("Homie listens on Telegram").setContentText("Messages to your bot control the TV").setContentIntent(open).build());
        Bot b = Homie.get(this).bot;
        if (!b.set()) { stopSelf(); return START_NOT_STICKY; }
        b.start();
        if (net == null) {
            net = new ConnectivityManager.NetworkCallback() {
                private boolean before;
                @Override public void onAvailable(Network n) { if (before) b.check(true); before = true; }
            };
            getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(net);
        }
        again(this);
        return START_STICKY;
    }

    @Override public void onDestroy() { Homie.get(this).bot.stop(); if (net != null) getSystemService(ConnectivityManager.class).unregisterNetworkCallback(net); getSystemService(AlarmManager.class).cancel(alarm(this)); super.onDestroy(); }

    private static PendingIntent alarm(Context c) { return PendingIntent.getBroadcast(c, 1, new Intent(c, Check.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT); }
    private static void again(Context c) { c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + EVERY, alarm(c)); }

    /** Wakes the phone now and then, in case the connection died while it slept. */
    public static final class Check extends BroadcastReceiver {
        private static long real, awake;
        @Override public void onReceive(Context c, Intent i) {
            Bot b = Homie.get(c).bot; if (!b.set()) return;
            long r = SystemClock.elapsedRealtime(), u = SystemClock.uptimeMillis();
            if (real > 0 && r > real) android.util.Log.i("Homie", "phone slept " + (100 - 100 * (u - awake) / (r - real)) + "% of the last " + (r - real) / 1000 + " s");
            real = r; awake = u;
            b.check(false); again(c);
        }
    }
    @Override public IBinder onBind(Intent i) { return null; }

    public static final class Again extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) start(c);
        }
    }
}
