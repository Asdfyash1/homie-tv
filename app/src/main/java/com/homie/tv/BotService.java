package com.homie.tv;

import android.app.*;
import android.content.*;
import android.os.*;

/** Keeps the Telegram bot listening while the phone is locked, and starts it again after a restart or an update. */
public final class BotService extends Service {
    private PowerManager.WakeLock lock;

    static void start(Context c) { if (Homie.get(c).bot.set()) c.startForegroundService(new Intent(c, BotService.class)); }

    @Override public int onStartCommand(Intent i, int f, int id) {
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("telegram", "Telegram commands", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        startForeground(2, new Notification.Builder(this, "telegram").setSmallIcon(R.drawable.icon).setContentTitle("Homie listens on Telegram").setContentText("Messages to your bot control the TV").setContentIntent(open).build());
        Bot b = Homie.get(this).bot;
        if (!b.set()) { stopSelf(); return START_NOT_STICKY; }
        if (lock == null) { lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "homie:telegram"); lock.acquire(); }
        b.start();
        return START_STICKY;
    }

    @Override public void onDestroy() { Homie.get(this).bot.stop(); if (lock != null) lock.release(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }

    public static final class Again extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) start(c);
        }
    }
}
