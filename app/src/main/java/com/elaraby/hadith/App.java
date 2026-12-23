package com.elaraby.hadith;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.elaraby.hadith.data.ContentDb;
import com.elaraby.hadith.daily.DailyScheduler;
import com.elaraby.hadith.notify.Notifier;
import com.elaraby.hadith.notify.Scheduler;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        // Install the bundled data on first launch so the first search is instant.
        new Thread(() -> {
            try {
                ContentDb.ensureInstalled(App.this);
            } catch (Exception ignored) {
            }
        }).start();
        DailyScheduler.ensureScheduled(this);
        Notifier.ensureChannel(this);
        // Re-arm everything on every start: cheap, and it repairs any drift.
        try {
            Scheduler.rescheduleAll(this);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.elaraby.hadith.ui.ThemeManager.wrap(base));
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    DailyScheduler.CHANNEL_ID,
                    getString(R.string.notification_channel),
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription(getString(R.string.notification_channel_desc));
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 250, 150, 250});
            ch.enableLights(true);
            ch.setShowBadge(true);
            ch.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
            android.media.AudioAttributes attrs = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            ch.setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, attrs);
            nm.createNotificationChannel(ch);
            try {
                if (nm.getNotificationChannel(DailyScheduler.OLD_CHANNEL_ID) != null) {
                    nm.deleteNotificationChannel(DailyScheduler.OLD_CHANNEL_ID);
                }
            } catch (Throwable ignored) {
            }
        }
    }
}
