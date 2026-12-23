package com.elaraby.hadith.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The content database ships inside the APK and is copied once on first launch.
 * A data update is a new APK with a new asset: the copy is replaced, and the
 * user's own database (favourites, daily history) is untouched.
 */
public final class ContentDb {

    /** Bumped by hand whenever the bundled hadith.db changes; the installed copy follows it. */
    public static final String CONTENT_VERSION = "2026-12-23.1";
    public static final String ASSET_DB = "hadith.db";
    public static final String DB_NAME = "hadith.db";

    private ContentDb() {}

    public static File dbFile(Context ctx) {
        return ctx.getDatabasePath(DB_NAME);
    }

    public static boolean hasBundledData(Context ctx) {
        try {
            String[] names = ctx.getAssets().list("");
            if (names == null) return false;
            for (String n : names) if (ASSET_DB.equals(n)) return true;
        } catch (IOException ignored) {
        }
        return false;
    }

    /** Copies the bundled database when it is missing or newer than the copy. */
    public static synchronized void ensureInstalled(Context ctx) throws IOException {
        File target = dbFile(ctx);
        File parent = target.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        if (!hasBundledData(ctx)) return;

        // a content pack that is newer than this APK's asset wins: it is the only way a text
        // correction reaches him without a new build, so an APK update must not undo it
        if (ContentPack.packInstalled(ctx)) return;

        long assetSize = assetLength(ctx);
        String wanted = CONTENT_VERSION + ":" + assetSize;
        File stamp = new File(target.getPath() + ".stamp");
        if (target.exists() && stamp.exists() && wanted.equals(read(stamp))) return;

        File tmp = new File(target.getPath() + ".tmp");
        InputStream in = ctx.getAssets().open(ASSET_DB);
        OutputStream out = new FileOutputStream(tmp);
        byte[] buf = new byte[128 * 1024];
        try {
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
        } finally {
            try { out.close(); } catch (IOException ignored) {}
            try { in.close(); } catch (IOException ignored) {}
        }
        if (target.exists() && !target.delete()) throw new IOException("cannot replace content db");
        if (!tmp.renameTo(target)) throw new IOException("cannot install content db");
        write(stamp, wanted);
    }

    public static SQLiteDatabase open(Context ctx) {
        File f = dbFile(ctx);
        if (!f.exists()) {
            try {
                ensureInstalled(ctx);
            } catch (IOException e) {
                throw new IllegalStateException("content database unavailable", e);
            }
        }
        return SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
    }

    private static long assetLength(Context ctx) {
        InputStream in = null;
        try {
            in = ctx.getAssets().open(ASSET_DB);
            return in.available();
        } catch (IOException e) {
            return 0;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) {}
        }
    }

    private static String read(File f) {
        try {
            byte[] b = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try { in.read(b); } finally { in.close(); }
            return new String(b, "UTF-8").trim();
        } catch (IOException e) {
            return "";
        }
    }

    private static void write(File f, String s) {
        try {
            FileOutputStream out = new FileOutputStream(f);
            try { out.write(s.getBytes("UTF-8")); } finally { out.close(); }
        } catch (IOException ignored) {
        }
    }
}
