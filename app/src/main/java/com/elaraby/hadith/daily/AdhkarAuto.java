package com.elaraby.hadith.daily;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/**
 * The two daily adhkar times: one for the morning list, one for the evening list, each switched on
 * on its own. An exact alarm fires at the chosen minute, and a second exact alarm five minutes
 * later starts playback unless the app was opened in between.
 */
public final class AdhkarAuto {

    public static final String MORNING = "morning";
    public static final String EVENING = "evening";

    /** minutes past midnight, the defaults his list starts from */
    public static final int DEFAULT_MORNING = 6 * 60;
    public static final int DEFAULT_EVENING = 18 * 60;

    /** how long he has to open the app before playback starts by itself */
    public static final int GRACE_MINUTES = 5;

    private static final String PREFS = "adhkar_auto";

    private AdhkarAuto() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean on(Context c, String which) {
        return p(c).getBoolean(which + "_on", false);
    }

    public static void setOn(Context c, String which, boolean on) {
        p(c).edit().putBoolean(which + "_on", on).apply();
        if (on) schedule(c, which);
        else cancel(c, which);
    }

    public static int minutes(Context c, String which) {
        int def = MORNING.equals(which) ? DEFAULT_MORNING : DEFAULT_EVENING;
        int raw = p(c).getInt(which + "_min", def);
        int fixed = normalize(which, raw);
        // قيمة قديمة اتحفظت في الفترة الغلط (٨ صباحًا للمساء) بتتصحح أول ما تتقرأ
        if (fixed != raw) p(c).edit().putInt(which + "_min", fixed).apply();
        return fixed;
    }

    /**
     * الصباح من ١٢:٠٠ ص لـ١١:٥٩ ص، والمساء من ١٢:٠٠ م لـ١١:٥٩ م.
     * التصحيح بيحافظ على قراءة الساعة ويغيّر الفترة بس: ٨:٠٠ م في صف الصباح تبقى ٨:٠٠ ص.
     */
    public static int normalize(String which, int minutes) {
        int h = minutes / 60, mm = minutes % 60;
        if (h < 0) h = 0;
        if (h > 23) h = 23;
        if (MORNING.equals(which)) {
            if (h >= 12) h -= 12;
        } else if (h < 12) {
            h += 12;
        }
        return h * 60 + mm;
    }

    public static void setMinutes(Context c, String which, int min) {
        int fixed = normalize(which, min);
        p(c).edit().putInt(which + "_min", fixed).apply();
        if (on(c, which)) schedule(c, which);
    }

    /** «٦:٠٠ ص» — the time as the settings row shows it */
    public static String label(Context c, String which) {
        int m = minutes(c, which);
        int h = m / 60, mm = m % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String tail = h < 12 ? "ص" : "م";
        return com.elaraby.hadith.tasbih.Digits.ar(h12) + ":" + pad(mm) + " " + tail;
    }

    private static String pad(int v) {
        String s = com.elaraby.hadith.tasbih.Digits.ar(v);
        return s.length() == 1 ? "٠" + s : s;
    }

    /** both lists back in the alarm manager, after a restart or a settings change */
    public static void scheduleAll(Context c) {
        for (String w : new String[]{MORNING, EVENING}) {
            if (on(c, w)) schedule(c, w); else cancel(c, w);
        }
    }

    /** puts the next occurrence of this list in the alarm manager */
    public static void schedule(Context c, String which) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long at = nextAt(minutes(c, which));
        PendingIntent pi = pi(c, which, AutoReceiver.NOTIFY);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void cancel(Context c, String which) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pi(c, which, AutoReceiver.NOTIFY));
        am.cancel(pi(c, which, AutoReceiver.PLAY));
    }

    /** the alarm five minutes after the notification: playback starts if it is still set */
    public static void scheduleGrace(Context c, String which) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long at = System.currentTimeMillis() + GRACE_MINUTES * 60_000L;
        PendingIntent pi = pi(c, which, AutoReceiver.PLAY);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    /**
     * Called from every screen's onResume: he opened the app inside the grace window, so the
     * pending playback for today is dropped and the next day's alarm is put back.
     */
    public static void opened(Context c) {
        boolean changed = false;
        for (String w : new String[]{MORNING, EVENING}) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) continue;
            PendingIntent pi = pi(c, w, AutoReceiver.PLAY);
            am.cancel(pi);
            changed = true;
        }
        if (changed) for (String w : new String[]{MORNING, EVENING}) if (on(c, w)) schedule(c, w);
    }

    private static long nextAt(int minutes) {
        Calendar k = Calendar.getInstance();
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, minutes / 60);
        at.set(Calendar.MINUTE, minutes % 60);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if (!at.after(k)) at.add(Calendar.DAY_OF_YEAR, 1);
        return at.getTimeInMillis();
    }

    private static PendingIntent pi(Context c, String which, String action) {
        Intent i = new Intent(c, AutoReceiver.class);
        i.setAction(action);
        i.putExtra("which", which);
        int code = (which + action).hashCode();
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, code, i, flags);
    }
}
