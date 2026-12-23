package com.elaraby.hadith.notify;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.elaraby.hadith.prayer.PrayerTimes;

import java.util.Calendar;

/**
 * Keeps one alarm per notification slot. Prayer slots are recomputed from the
 * sun each time they fire, so the times follow the year without any table.
 */
public final class Scheduler {

    private Scheduler() {}

    public static void rescheduleAll(Context c) {
        for (int i = 0; i < 5; i++) {
            schedule(c, Plan.KIND_PRAYER, i);
            schedule(c, Plan.KIND_PRE, i);
        }
        for (int i = 0; i < Plan.MAX_EXTRA; i++) schedule(c, Plan.KIND_EXTRA, i);
    }

    public static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < 5; i++) {
            am.cancel(pi(c, Plan.KIND_PRAYER, i));
            am.cancel(pi(c, Plan.KIND_PRE, i));
        }
        for (int i = 0; i < Plan.MAX_EXTRA; i++) am.cancel(pi(c, Plan.KIND_EXTRA, i));
    }

    public static void schedule(Context c, String kind, int index) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent existing = pi(c, kind, index);
        long at = nextAt(c, kind, index);
        if (at <= 0) {
            am.cancel(existing);
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, existing);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, existing);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, existing);
        }
    }

    /** Milliseconds of the next time this slot should fire, or 0 if it is off. */
    static long nextAt(Context c, String kind, int index) {
        if (!Plan.master(c)) return 0;
        Calendar now = Calendar.getInstance();
        long nowMs = now.getTimeInMillis();

        if (Plan.KIND_EXTRA.equals(kind)) {
            if (index >= Plan.extraCount(c) || !Plan.extraOn(c, index)) return 0;
            int minutes = Plan.extraHour(c, index) * 60 + Plan.extraMinute(c, index);
            return at(now, minutes, 0);
        }

        if (index < 0 || index > 4 || !Plan.prayerOn(c, index)) return 0;
        int offset = Plan.KIND_PRE.equals(kind) ? -Plan.preAdhan(c) : 0;
        if (Plan.KIND_PRE.equals(kind) && Plan.preAdhan(c) == 0) return 0;

        int[] today = Plan.prayerMinutes(c, now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
        long candidate = at(now, today[index], offset);
        if (candidate > nowMs) return candidate;

        Calendar tomorrow = (Calendar) now.clone();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        int[] next = Plan.prayerMinutes(c, tomorrow.get(Calendar.YEAR),
                tomorrow.get(Calendar.MONTH) + 1, tomorrow.get(Calendar.DAY_OF_MONTH));
        return at(tomorrow, next[index], offset);
    }

    private static long at(Calendar day, int minutesOfDay, int offsetMinutes) {
        Calendar t = (Calendar) day.clone();
        t.set(Calendar.HOUR_OF_DAY, 0);
        t.set(Calendar.MINUTE, 0);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        long ms = t.getTimeInMillis() + (minutesOfDay + offsetMinutes) * 60000L;
        long now = System.currentTimeMillis();
        if (ms <= now) ms += 24 * 3600 * 1000L;
        return ms;
    }

    static PendingIntent pi(Context c, String kind, int index) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("com.elaraby.hadith.ALARM");
        i.putExtra("kind", kind);
        i.putExtra("index", index);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, requestCode(kind, index), i, flags);
    }

    static int requestCode(String kind, int index) {
        int base = Plan.KIND_PRAYER.equals(kind) ? 2100
                : Plan.KIND_PRE.equals(kind) ? 2200 : 2300;
        return base + index;
    }

    /** The five times for today, for the settings screen. */
    public static int[] today(Context c) {
        int[] t = Plan.prayerMinutesToday(c);
        return t == null ? new int[]{0, 0, 0, 0, 0} : t;
    }

    static String debug(Context c, int index) {
        return PrayerTimes.clock(today(c)[index]);
    }
}
