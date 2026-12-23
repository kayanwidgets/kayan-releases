package com.elaraby.hadith.daily;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.R;
import com.elaraby.hadith.data.Hadith;

/** Fires at the chosen time, shows today's hadith, then schedules tomorrow. */
public class DailyReceiver extends BroadcastReceiver {

    private static final int NOTIFICATION_ID = 5101;

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Hadith h = DailyPicker.today(context);
            if (h != null) notify(context, h);
        } catch (Exception ignored) {
        }
        DailyScheduler.schedule(context);
    }

    private void notify(Context c, Hadith h) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent open = new Intent(c, HadithDetailActivity.class);
        open.putExtra(HadithDetailActivity.EXTRA_ID, h.id);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 0, open, flags);

        String body = h.text.length() > 160 ? h.text.substring(0, 160).trim() + "…" : h.text;

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(c, DailyScheduler.CHANNEL_ID)
                : new Notification.Builder(c);
        b.setContentTitle(c.getString(R.string.hadith_of_day))
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setSmallIcon(R.drawable.ic_notif)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_ALL)
                .setCategory(Notification.CATEGORY_REMINDER);
        nm.notify(NOTIFICATION_ID, b.build());
    }
}
