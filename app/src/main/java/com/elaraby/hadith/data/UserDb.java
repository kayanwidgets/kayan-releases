package com.elaraby.hadith.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Favourites, daily rotation state and search history. Survives data updates. */
public final class UserDb extends SQLiteOpenHelper {

    public static final String NAME = "user.db";
    public static final int VERSION = 3;

    private static UserDb instance;

    private UserDb(Context ctx) {
        super(ctx.getApplicationContext(), NAME, null, VERSION);
    }

    public static synchronized UserDb get(Context ctx) {
        if (instance == null) instance = new UserDb(ctx);
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE favourites (hadith_id TEXT PRIMARY KEY, coll TEXT, added_at INTEGER)");
        db.execSQL("CREATE TABLE daily_shown (hadith_id TEXT PRIMARY KEY, shown_on TEXT)");
        db.execSQL("CREATE TABLE search_history (id INTEGER PRIMARY KEY AUTOINCREMENT, query TEXT, searched_at INTEGER)");
        db.execSQL("CREATE TABLE notif_shown (hadith_id TEXT PRIMARY KEY, shown_on TEXT)");
        db.execSQL("CREATE TABLE adhkar_done (day TEXT NOT NULL, dhikr_id TEXT NOT NULL, "
                + "taps INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (day, dhikr_id))");
        db.execSQL("CREATE INDEX adhkar_done_day ON adhkar_done (day)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v2: which hadith each notification carried, so a day never repeats one.
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS notif_shown (hadith_id TEXT PRIMARY KEY, shown_on TEXT)");
        }
        // v3: which adhkar were finished on which day, so progress can be read over
        // a week, a month and a year, not only today.
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS adhkar_done (day TEXT NOT NULL, dhikr_id TEXT NOT NULL, "
                    + "taps INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (day, dhikr_id))");
            db.execSQL("CREATE INDEX IF NOT EXISTS adhkar_done_day ON adhkar_done (day)");
        }
    }
}
