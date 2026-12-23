package com.elaraby.hadith.daily;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.elaraby.hadith.data.ContentDb;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.data.UserDb;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One hadith per day: the same one all day, and no repetition until the whole
 * collection has been shown once.
 */
public final class DailyPicker {

    private DailyPicker() {}

    public static Hadith today(Context ctx) {
        return forDate(ctx, LocalDate.now().toString());
    }

    public static Hadith forDate(Context ctx, String isoDate) {
        HadithRepository repo = HadithRepository.get(ctx);
        int total = repo.total();
        if (total == 0) return null;

        // One hadith per day means the same one all day: the day's pick is remembered with
        // its date and handed back on every later call. Without this the screen picked a new
        // hadith each time it was rebuilt, and the «hadith of the day» changed under him.
        String todayPick = idForDate(ctx, isoDate);
        if (todayPick != null) {
            Hadith same = repo.get(todayPick);
            if (same != null) return same;
        }

        Set<String> shown = shownIds(ctx);
        long seed = LocalDate.parse(isoDate).toEpochDay();
        int start = (int) Math.floorMod(seed * 7919L, (long) total);

        SQLiteDatabase db = ContentDb.open(ctx);
        try {
            // Two windows, not one query per candidate: this runs on the home screen,
            // and a user who has seen most of the collection must not wait for a scan.
            List<String> candidates = window(db, start, 200);
            for (String id : window(db, 0, 200)) {
                if (!candidates.contains(id)) candidates.add(id);
            }
            for (String id : candidates) {
                if (!shown.contains(id)) {
                    markShown(ctx, id, isoDate);
                    return repo.get(id);
                }
            }
            clearShown(ctx);
            if (!candidates.isEmpty()) {
                markShown(ctx, candidates.get(0), isoDate);
                return repo.get(candidates.get(0));
            }
            return null;
        } finally {
            db.close();
        }
    }

    private static List<String> window(SQLiteDatabase db, int start, int size) {
        List<String> out = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT id FROM hadiths ORDER BY rowid LIMIT ? OFFSET ?",
                new String[]{String.valueOf(size), String.valueOf(start)});
        try {
            while (c.moveToNext()) out.add(c.getString(0));
        } finally {
            c.close();
        }
        return out;
    }

    private static String idForDate(Context ctx, String isoDate) {
        Cursor c = UserDb.get(ctx).getReadableDatabase().rawQuery(
                "SELECT hadith_id FROM daily_shown WHERE shown_on = ? LIMIT 1",
                new String[]{isoDate});
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    private static Set<String> shownIds(Context ctx) {
        Set<String> set = new HashSet<>();
        Cursor c = UserDb.get(ctx).getReadableDatabase()
                .rawQuery("SELECT hadith_id FROM daily_shown", null);
        try {
            while (c.moveToNext()) set.add(c.getString(0));
        } finally {
            c.close();
        }
        return set;
    }

    private static void markShown(Context ctx, String id, String isoDate) {
        ContentValues v = new ContentValues();
        v.put("hadith_id", id);
        v.put("shown_on", isoDate);
        UserDb.get(ctx).getWritableDatabase()
                .insertWithOnConflict("daily_shown", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static void clearShown(Context ctx) {
        UserDb.get(ctx).getWritableDatabase().delete("daily_shown", null, null);
    }
}
