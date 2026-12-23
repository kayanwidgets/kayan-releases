package com.elaraby.hadith.notify;

import android.content.Context;
import android.content.SharedPreferences;

import com.elaraby.hadith.prayer.Method;
import com.elaraby.hadith.prayer.PrayerTimes;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Every notification decision in one place: the master switch, the five prayer
 * alerts and their pre-adhan warning, the extra hadith reminders and their
 * times and kinds. Stored in the same preferences file the rest of the app uses.
 */
public final class Plan {

    public static final String KIND_PRAYER = "prayer";
    public static final String KIND_PRE = "pre";
    public static final String KIND_EXTRA = "extra";

    public static final String TYPE_RANDOM = "random";
    public static final String TYPE_DAILY = "daily";
    public static final String TYPE_FAV = "fav";

    public static final int MAX_EXTRA = 10;

    private Plan() {}

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    // ---- master
    public static boolean master(Context c) { return p(c).getBoolean("notif_master", true); }
    public static void setMaster(Context c, boolean on) {
        p(c).edit().putBoolean("notif_master", on).apply();
    }

    // ---- prayers
    public static boolean prayerOn(Context c, int i) {
        return p(c).getBoolean("prayer_on_" + i, true);
    }
    public static void setPrayerOn(Context c, int i, boolean on) {
        p(c).edit().putBoolean("prayer_on_" + i, on).apply();
    }
    public static int preAdhan(Context c) { return p(c).getInt("preadhan", 0); }
    public static void setPreAdhan(Context c, int minutes) {
        p(c).edit().putInt("preadhan", minutes).apply();
    }

    // ---- place and method
    public static Method method(Context c) { return Method.of(p(c).getString("method", Method.EGYPT.name())); }
    public static void setMethod(Context c, Method m) { p(c).edit().putString("method", m.name()).apply(); }

    public static boolean useLocation(Context c) { return p(c).getBoolean("use_location", true); }
    public static void setUseLocation(Context c, boolean on) {
        p(c).edit().putBoolean("use_location", on).apply();
    }
    public static String cityName(Context c) { return p(c).getString("city_name", "القاهرة"); }
    public static double cityLat(Context c) { return Double.longBitsToDouble(p(c).getLong("city_lat", Double.doubleToLongBits(30.0444))); }
    public static double cityLon(Context c) { return Double.longBitsToDouble(p(c).getLong("city_lon", Double.doubleToLongBits(31.2357))); }
    public static void setCity(Context c, String name, double lat, double lon) {
        p(c).edit().putString("city_name", name)
                .putLong("city_lat", Double.doubleToLongBits(lat))
                .putLong("city_lon", Double.doubleToLongBits(lon)).apply();
    }
    public static void setFix(Context c, double lat, double lon) {
        p(c).edit().putLong("fix_lat", Double.doubleToLongBits(lat))
                .putLong("fix_lon", Double.doubleToLongBits(lon))
                .putLong("fix_at", System.currentTimeMillis()).apply();
    }
    public static boolean hasFix(Context c) { return p(c).getLong("fix_at", 0) > 0; }

    public static double lat(Context c) {
        if (useLocation(c) && hasFix(c)) return Double.longBitsToDouble(p(c).getLong("fix_lat", 0));
        return cityLat(c);
    }
    public static double lon(Context c) {
        if (useLocation(c) && hasFix(c)) return Double.longBitsToDouble(p(c).getLong("fix_lon", 0));
        return cityLon(c);
    }

    // ---- the five times for a given day
    public static int[] prayerMinutes(Context c, int year, int month, int day) {
        return PrayerTimes.compute(lat(c), lon(c), TimeZone.getDefault(), year, month, day, method(c));
    }

    public static int[] prayerMinutesToday(Context c) {
        Calendar now = Calendar.getInstance();
        return prayerMinutes(c, now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH));
    }

    // ---- extra reminders
    public static int extraCount(Context c) { return p(c).getInt("extra_count", 3); }

    public static void setExtraCount(Context c, int n) {
        n = Math.max(1, Math.min(MAX_EXTRA, n));
        int old = extraCount(c);
        SharedPreferences.Editor e = p(c).edit().putInt("extra_count", n);
        e.apply();
        if (n > old) {
            // spread the new ones evenly across the day, avoiding the ones he set
            int[] defaults = spread(n);
            for (int i = old; i < n; i++) {
                p(c).edit().putInt("extra_h_" + i, defaults[i] / 60)
                        .putInt("extra_m_" + i, defaults[i] % 60).apply();
            }
        }
    }

    /** Evenly spaced times from 8:00 to 21:30, so the reminders never bunch. */
    public static int[] spread(int n) {
        int[] out = new int[n];
        int start = 8 * 60, end = 21 * 60 + 30;
        if (n == 1) { out[0] = 14 * 60; return out; }
        for (int i = 0; i < n; i++) out[i] = start + (end - start) * i / (n - 1);
        return out;
    }

    public static boolean extraOn(Context c, int i) { return p(c).getBoolean("extra_on_" + i, true); }
    public static void setExtraOn(Context c, int i, boolean on) {
        p(c).edit().putBoolean("extra_on_" + i, on).apply();
    }
    public static int extraHour(Context c, int i) { return p(c).getInt("extra_h_" + i, spread(MAX_EXTRA)[i] / 60); }
    public static int extraMinute(Context c, int i) { return p(c).getInt("extra_m_" + i, spread(MAX_EXTRA)[i] % 60); }
    public static void setExtraTime(Context c, int i, int h, int m) {
        p(c).edit().putInt("extra_h_" + i, h).putInt("extra_m_" + i, m).apply();
    }
    public static String extraType(Context c, int i) {
        return p(c).getString("extra_type_" + i, TYPE_RANDOM);
    }
    public static void setExtraType(Context c, int i, String type) {
        p(c).edit().putString("extra_type_" + i, type).apply();
    }
}
