package fr.nagarack.quiz;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Garde la partie active quand l'animateur passe sur une autre appli, comme Spotify. */
public final class PartieService extends Service {
    private PowerManager.WakeLock eveil; private WifiManager.WifiLock wifi;

    static void lancer(Context c, Intent i) {
        try {
            if (Build.VERSION.SDK_INT >= 26) Context.class.getMethod("startForegroundService", Intent.class).invoke(c, i);
            else c.startService(i);
        } catch (Exception e) { /* refuse par le telephone : la partie marche, sans protection */ }
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        PendingIntent retour = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this);
        if (Build.VERSION.SDK_INT >= 26) try {
            // NotificationChannel n'existe pas dans le SDK 23 utilise pour compiler
            Class<?> k = Class.forName("android.app.NotificationChannel");
            Object canal = k.getConstructor(String.class, CharSequence.class, int.class).newInstance("partie", "Partie en cours", 2);
            NotificationManager.class.getMethod("createNotificationChannel", k).invoke(getSystemService(NOTIFICATION_SERVICE), canal);
            Notification.Builder.class.getMethod("setChannelId", String.class).invoke(b, "partie");
        } catch (Exception e) { /* impossible depuis Android 8 */ }
        startForeground(1, b.setSmallIcon(android.R.drawable.ic_media_play).setColor(0xFF1549D6).setContentTitle("Partie en cours")
            .setContentText("Touchez pour revenir au quiz").setContentIntent(retour).setOngoing(true).build());
        if (eveil == null) {
            eveil = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "quiz:partie");
            eveil.setReferenceCounted(false); eveil.acquire(4 * 3600 * 1000L);
            wifi = ((WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "quiz:partie");
            wifi.setReferenceCounted(false); wifi.acquire();
        }
        return START_NOT_STICKY;
    }

    @Override public void onTaskRemoved(Intent i) { stopSelf(); }
    @Override public void onDestroy() {
        if (eveil != null && eveil.isHeld()) eveil.release();
        if (wifi != null && wifi.isHeld()) wifi.release();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
