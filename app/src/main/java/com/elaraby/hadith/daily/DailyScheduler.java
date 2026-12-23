package com.elaraby.hadith.daily;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** Daily "hadith of the day" reminder: local alarm, no server. */
public final class DailyScheduler {

    /**
     * The id carries a version on purpose: Android freezes a channel's importance the moment
     * it is created, so the older «daily_hadith» at default importance can never be raised in
     * code. A new id takes the new importance and the old one is removed.
     */
    public static final String CHANNEL_ID = "daily_hadith_v2";
    public static final String OLD_CHANNEL_ID = "daily_hadith";
    private static final int REQUEST = 4201;

    private DailyScheduler() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context c) {
        return prefs(c).getBoolean("daily_enabled", false);
    }

    public static int hour(Context c) {
        return prefs(c).getInt("daily_hour", 9);
    }

    public static int minute(Context c) {
        return prefs(c).getInt("daily_minute", 0);
    }

    public static void setTime(Context c, int hour, int minute) {
        prefs(c).edit().putInt("daily_hour", hour).putInt("daily_minute", minute).apply();
        if (isEnabled(c)) schedule(c);
    }

    public static void setEnabled(Context c, boolean on) {
        prefs(c).edit().putBoolean("daily_enabled", on).apply();
        if (on) schedule(c);
        else cancel(c);
    }

    /** Called at start-up and after boot: keeps the alarm alive without duplicates. */
    public static void ensureScheduled(Context c) {
        if (isEnabled(c)) schedule(c);
    }

    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long at = nextTrigger(hour(c), minute(c));
        PendingIntent pi = pending(c, PendingIntent.FLAG_UPDATE_CURRENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pending(c, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    private static PendingIntent pending(Context c, int flags) {
        Intent i = new Intent(c, DailyReceiver.class);
        int f = flags;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, REQUEST, i, f);
    }

    static long nextTrigger(int hour, int minute) {
        Calendar now = Calendar.getInstance();
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= now.getTimeInMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        return next.getTimeInMillis();
    }
}
