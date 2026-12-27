package com.homie.tv;

import android.app.*;
import android.content.*;
import android.os.*;

/** Keeps "Hey Homie" listening when the app is not on screen. */
public final class HomieService extends Service {
    private PowerManager.WakeLock lock;

    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i != null && "stop".equals(i.getAction())) { getSharedPreferences("s", 0).edit().putBoolean("free", false).apply(); stopSelf(); return START_NOT_STICKY; }
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("ears", "Hands-free listening", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, HomieService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "ears").setSmallIcon(R.drawable.icon).setContentTitle("Listening for \"Hey Homie\"")
                .setContentText("The microphone is on").setContentIntent(open).addAction(new Notification.Action.Builder(null, "Turn off", stop).build()).build());
        if (lock == null) { lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "homie:ears"); lock.acquire(); }
        Homie.get(this).setHandsFree(true);
        return START_STICKY;
    }

    @Override public void onDestroy() { Homie.get(this).setHandsFree(false); if (lock != null) lock.release(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
