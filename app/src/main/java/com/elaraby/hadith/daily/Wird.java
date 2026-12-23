package com.elaraby.hadith.daily;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.elaraby.hadith.data.ContentDb;
import com.elaraby.hadith.data.HadithRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The daily portion: five hadiths that stay the same for the whole day, and the
 * streak of days finished. Nothing is chosen at random per launch: the date is
 * the seed, so the same day always gives the same five.
 */
public final class Wird {

    public static final int SIZE = 5;
    private static final String PREFS = "wird";

    private Wird() { }

    public static String today() {
        return LocalDate.now().toString();
    }

    /** Five ids for one day: spread across the collection, no repeats within the day. */
    public static List<String> idsFor(Context ctx, String isoDate) {
        List<String> out = new ArrayList<>();
        // Only rows that carry a clean matn: a row whose matn is missing falls back
        // to the full chain, and the daily list has to read like a hadith, not a sanad.
        int total = poolSize(ctx);
        if (total < SIZE) return out;
        long seed = LocalDate.parse(isoDate).toEpochDay();
        int start = (int) Math.floorMod(seed * 7919L, (long) total);
        int step = Math.max(1, total / SIZE);
        SQLiteDatabase db = ContentDb.open(ctx);
        try {
            for (int k = 0; k < SIZE; k++) {
                String id = idAt(db, (start + k * step) % total);
                if (id != null && !out.contains(id)) out.add(id);
            }
            // top-up from the head of the pool, bounded, instead of scanning the whole table
            for (int i = 0; out.size() < SIZE && i < Math.min(total, 200); i++) {
                String id = idAt(db, i);
                if (id != null && !out.contains(id)) out.add(id);
            }
        } finally {
            db.close();
        }
        return out;
    }

    private static int poolSize(Context ctx) {
        SQLiteDatabase db = ContentDb.open(ctx);
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM hadiths WHERE " + POOL, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
            db.close();
        }
    }

    private static final String POOL = "matn IS NOT NULL AND length(matn) > 40";

    private static String idAt(SQLiteDatabase db, int index) {
        Cursor c = db.rawQuery("SELECT id FROM hadiths WHERE " + POOL
                + " ORDER BY rowid LIMIT 1 OFFSET ?", new String[]{String.valueOf(index)});
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<String> readIds(Context c, String isoDate) {
        List<String> out = new ArrayList<>();
        for (String p : prefs(c).getString("read." + isoDate, "").split(",")) {
            if (!p.trim().isEmpty()) out.add(p.trim());
        }
        return out;
    }

    public static boolean isRead(Context c, String isoDate, String id) {
        return readIds(c, isoDate).contains(id);
    }

    public static int readCount(Context c, String isoDate) {
        int n = 0;
        for (String id : idsFor(c, isoDate)) if (isRead(c, isoDate, id)) n++;
        return n;
    }

    /** Marks one hadith read. Returns true when that was the last of the day. */
    public static boolean markRead(Context c, String isoDate, String id) {
        List<String> r = readIds(c, isoDate);
        if (!r.contains(id)) {
            r.add(id);
            prefs(c).edit().putString("read." + isoDate, join(r)).apply();
        }
        if (readCount(c, isoDate) >= SIZE) {
            finish(c, isoDate);
            return true;
        }
        return false;
    }

    private static void finish(Context c, String isoDate) {
        SharedPreferences p = prefs(c);
        String last = p.getString("last_done", "");
        if (isoDate.equals(last)) return;
        String yesterday = LocalDate.parse(isoDate).minusDays(1).toString();
        int streak = yesterday.equals(last) ? p.getInt("streak", 0) + 1 : 1;
        p.edit()
                .putInt("streak", streak)
                .putInt("best", Math.max(streak, p.getInt("best", 0)))
                .putString("last_done", isoDate)
                .apply();
    }

    /** The streak as it stands: it holds until a whole day is missed. */
    public static int streak(Context c) {
        SharedPreferences p = prefs(c);
        String last = p.getString("last_done", "");
        if (last.isEmpty()) return 0;
        String today = today();
        String yesterday = LocalDate.now().minusDays(1).toString();
        if (today.equals(last) || yesterday.equals(last)) return p.getInt("streak", 0);
        return 0;
    }

    public static int best(Context c) {
        return prefs(c).getInt("best", 0);
    }

    private static String join(List<String> ids) {
        StringBuilder b = new StringBuilder();
        for (String id : ids) {
            if (b.length() > 0) b.append(',');
            b.append(id);
        }
        return b.toString();
    }
}
