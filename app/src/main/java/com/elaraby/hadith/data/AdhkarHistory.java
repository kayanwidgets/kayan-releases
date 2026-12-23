package com.elaraby.hadith.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Durable record of which adhkar were finished on which day, and the four
 * horizons the progress is measured over: day, week, month, year.
 *
 * <p>Rows live in {@link UserDb}, which is the app's own database and survives an
 * app update, unlike a reinstall. One row per record per day, written only when
 * a record is actually finished, so a quiet day costs nothing.
 *
 * <p>Nothing here hard-codes how many records a set has: the totals are derived
 * from the size handed in, so a set of 24 and a set of 26 both work, and the
 * pending decision between them needs no rewrite.
 */
public final class AdhkarHistory {

    /** How long a day is kept. A year view needs 366, so keep a little more. */
    public static final int KEEP_DAYS = 400;

    /** The four horizons. */
    public enum Span { DAY, WEEK, MONTH, YEAR }

    private AdhkarHistory() { }

    // ---------------------------------------------------------------- storage

    private static SQLiteDatabase db(Context c) {
        return UserDb.get(c).getWritableDatabase();
    }

    /** Today as yyyy-MM-dd in the phone's own time zone. */
    public static String today() {
        return LocalDate.now().toString();
    }

    /** Records one finished record for a day, with the tap count reached. */
    public static void mark(Context c, String day, String dhikrId, int taps) {
        ContentValues v = new ContentValues();
        v.put("day", day);
        v.put("dhikr_id", dhikrId);
        v.put("taps", taps);
        db(c).insertWithOnConflict("adhkar_done", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Takes a record back off a day, for an untap. */
    public static void unmark(Context c, String day, String dhikrId) {
        db(c).delete("adhkar_done", "day=? AND dhikr_id=?", new String[]{day, dhikrId});
    }

    public static boolean isDone(Context c, String day, String dhikrId) {
        Cursor k = db(c).rawQuery(
                "SELECT 1 FROM adhkar_done WHERE day=? AND dhikr_id=? LIMIT 1",
                new String[]{day, dhikrId});
        try {
            return k.moveToFirst();
        } finally {
            k.close();
        }
    }

    /** How many records were finished between two days, both ends included. */
    public static int done(Context c, String fromDay, String toDay) {
        Cursor k = db(c).rawQuery(
                "SELECT COUNT(*) FROM adhkar_done WHERE day>=? AND day<=?",
                new String[]{fromDay, toDay});
        try {
            return k.moveToFirst() ? k.getInt(0) : 0;
        } finally {
            k.close();
        }
    }

    /** The strongest single day inside a range, for the achievements screen. */
    public static int bestDay(Context c, String fromDay, String toDay) {
        Cursor k = db(c).rawQuery(
                "SELECT COALESCE(MAX(n),0) FROM (SELECT COUNT(*) AS n FROM adhkar_done "
                        + "WHERE day>=? AND day<=? GROUP BY day)",
                new String[]{fromDay, toDay});
        try {
            return k.moveToFirst() ? k.getInt(0) : 0;
        } finally {
            k.close();
        }
    }

    /** The run of days, ending today or yesterday, that each finished something. */
    public static int streak(Context c) {
        LocalDate d = LocalDate.now();
        if (done(c, d.toString(), d.toString()) == 0) d = d.minusDays(1);
        int n = 0;
        while (n < KEEP_DAYS) {
            String day = d.minusDays(n).toString();
            if (done(c, day, day) == 0) break;
            n++;
        }
        return n;
    }

    // -------------------------------------------------------------- horizons

    /** How many days a horizon covers, counted from the day it contains. */
    public static int daysIn(Span span, String day) {
        LocalDate d = LocalDate.parse(day);
        switch (span) {
            case DAY:
                return 1;
            case WEEK:
                return 7;
            case MONTH:
                return YearMonth.from(d).lengthOfMonth();
            case YEAR:
            default:
                return d.lengthOfYear();
        }
    }

    /** The first day of the horizon that contains {@code day}. */
    public static String firstDay(Span span, String day) {
        LocalDate d = LocalDate.parse(day);
        switch (span) {
            case WEEK: {
                // the phone's own first day of week: Saturday on an Arabic device
                WeekFields wf = WeekFields.of(Locale.getDefault());
                return d.with(wf.dayOfWeek(), 1).toString();
            }
            case MONTH:
                return d.withDayOfMonth(1).toString();
            case YEAR:
                return d.withDayOfYear(1).toString();
            case DAY:
            default:
                return d.toString();
        }
    }

    /**
     * The target for a horizon: the set's own record count times the days the
     * horizon covers. Derived, never stored, so a change of set size needs no
     * migration.
     */
    public static int total(Span span, int setSize, String day) {
        return setSize * daysIn(span, day);
    }

    /** What has been finished so far inside the horizon that contains {@code day}. */
    public static int doneIn(Context c, Span span, String day) {
        return done(c, firstDay(span, day), day);
    }

    /** 0..100, rounded down so a ring never shows a full circle before it is full. */
    public static int percent(int done, int total) {
        if (total <= 0) return 0;
        return Math.min(100, (int) Math.floor(done * 100.0 / total));
    }

    // ------------------------------------------------------------ housekeeping

    /** Drops days older than the retention window. Cheap: one statement, run at start. */
    public static void prune(Context c) {
        String keepFrom = LocalDate.now().minusDays(KEEP_DAYS).toString();
        db(c).delete("adhkar_done", "day<?", new String[]{keepFrom});
    }

    /**
     * Carries the old one-day SharedPreferences state into the table, once, so the
     * day the user is in the middle of is not lost when the app switches over.
     */
    public static void importLegacy(Context c) {
        SharedPreferences p = c.getSharedPreferences("adhkar_progress", Context.MODE_PRIVATE);
        if (p.getBoolean("migrated_to_db", false)) return;
        String day = p.getString("day", "");
        if (!day.isEmpty()) {
            Set<String> done = new HashSet<>();
            Set<String> raw = p.getStringSet("done", null);
            if (raw != null) done.addAll(raw);
            for (String key : p.getAll().keySet()) {
                if (!key.startsWith("t_")) continue;
                Object v = p.getAll().get(key);
                int taps = v instanceof Integer ? (Integer) v : 0;
                if (taps <= 0) continue;
                String id = key.substring(2);
                mark(c, day, id, taps);
                done.remove(id);
            }
            for (String id : done) mark(c, day, id, 1);
        }
        p.edit().putBoolean("migrated_to_db", true).apply();
    }
}
