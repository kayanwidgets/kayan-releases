package com.elaraby.hadith.notify;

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
import java.util.Random;
import java.util.Set;

/**
 * Picks the hadith for one notification so that no two notifications on the
 * same day carry the same hadith. When the pool for the day is used up it
 * starts again rather than showing a repeat.
 */
public final class UniqueHadith {

    private static final Random RNG = new Random();

    private UniqueHadith() {}

    public static Hadith next(Context c, String type) {
        if (Plan.TYPE_DAILY.equals(type)) return daily(c);
        if (Plan.TYPE_FAV.equals(type)) return favourite(c);
        return random(c);
    }

    private static Hadith daily(Context c) {
        try {
            return com.elaraby.hadith.daily.DailyPicker.today(c);
        } catch (Exception e) {
            return null;
        }
    }

    private static Hadith random(Context c) {
        try {
            HadithRepository repo = HadithRepository.get(c);
            int total = repo.total();
            if (total == 0) return null;
            Set<String> used = usedToday(c);
            SQLiteDatabase db = ContentDb.open(c);
            try {
                int start = RNG.nextInt(total);
                // one window of rows, not one query per candidate: this runs inside a
                // broadcast receiver and has to answer in seconds
                List<String> window = window(db, start, 120);
                for (String id : window) {
                    if (!used.contains(id)) {
                        mark(c, id);
                        return repo.get(id);
                    }
                }
                clearToday(c);
                if (!window.isEmpty()) {
                    mark(c, window.get(0));
                    return repo.get(window.get(0));
                }
                return null;
            } finally {
                db.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static Hadith favourite(Context c) {
        try {
            HadithRepository repo = HadithRepository.get(c);
            List<String> ids = new ArrayList<>();
            Cursor cur = UserDb.get(c).getReadableDatabase()
                    .rawQuery("SELECT hadith_id FROM favourites", null);
            try {
                while (cur.moveToNext()) ids.add(cur.getString(0));
            } finally {
                cur.close();
            }
            if (ids.isEmpty()) return random(c);
            Set<String> used = usedToday(c);
            List<String> free = new ArrayList<>();
            for (String id : ids) if (!used.contains(id)) free.add(id);
            if (free.isEmpty()) {
                clearToday(c);
                free = ids;
            }
            String pick = free.get(RNG.nextInt(free.size()));
            mark(c, pick);
            return repo.get(pick);
        } catch (Exception e) {
            return random(c);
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

    private static Set<String> usedToday(Context c) {
        Set<String> set = new HashSet<>();
        String today = LocalDate.now().toString();
        Cursor cur = UserDb.get(c).getReadableDatabase()
                .rawQuery("SELECT hadith_id FROM notif_shown WHERE shown_on = ?", new String[]{today});
        try {
            while (cur.moveToNext()) set.add(cur.getString(0));
        } finally {
            cur.close();
        }
        return set;
    }

    private static void mark(Context c, String id) {
        ContentValues v = new ContentValues();
        v.put("hadith_id", id);
        v.put("shown_on", LocalDate.now().toString());
        UserDb.get(c).getWritableDatabase()
                .insertWithOnConflict("notif_shown", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static void clearToday(Context c) {
        UserDb.get(c).getWritableDatabase().delete("notif_shown", "shown_on = ?",
                new String[]{LocalDate.now().toString()});
    }
}
