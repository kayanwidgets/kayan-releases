package com.elaraby.hadith.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;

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

    /** How far the one-time copy has got, 0 to 100. */
    public interface Progress {
        void onProgress(int percent);
    }

    /** true when the database is in place and up to date: no copy is needed */
    public static boolean ready(Context ctx) {
        File f = dbFile(ctx);
        if (!f.exists()) return false;
        if (ContentPack.packInstalled(ctx)) return true;
        File stamp = new File(f.getPath() + ".stamp");
        return stamp.exists() && (CONTENT_VERSION + ":" + assetLength(ctx)).equals(read(stamp));
    }

    /**
     * The first launch must not freeze: 216 MB of text is copied on a background thread, with
     * progress, and the screen that waits for it says so. When the copy is already done this
     * returns immediately.
     */
    public static void ensureInstalledAsync(final Context ctx, final Progress p,
                                            final Runnable done) {
        if (ready(ctx)) {
            if (p != null) p.onProgress(100);
            if (done != null) done.run();
            return;
        }
        new Thread(() -> {
            try {
                ensureInstalled(ctx, p);
            } catch (Exception ignored) {
            }
            if (done != null) new Handler(Looper.getMainLooper()).post(done);
        }, "content-install").start();
    }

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
        ensureInstalled(ctx, null);
    }

    public static synchronized void ensureInstalled(Context ctx, Progress p) throws IOException {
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

        // The old copy goes first: keeping it while the new one is written would need twice
        // the space, and the bundled database is always there to copy again if this is
        // interrupted, so nothing is lost by not holding two.
        if (target.exists() && !target.delete()) throw new IOException("cannot replace content db");
        File tmp = new File(target.getPath() + ".tmp");
        InputStream in = ctx.getAssets().open(ASSET_DB);
        OutputStream out = new FileOutputStream(tmp);
        byte[] buf = new byte[256 * 1024];
        long copied = 0;
        int lastPct = -1;
        try {
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                copied += n;
                if (assetSize > 0 && p != null) {
                    int pct = (int) Math.min(99, copied * 100 / assetSize);
                    if (pct != lastPct) {
                        lastPct = pct;
                        p.onProgress(pct);
                    }
                }
            }
            out.flush();
        } finally {
            try { out.close(); } catch (IOException ignored) {}
            try { in.close(); } catch (IOException ignored) {}
        }
        if (!tmp.renameTo(target)) throw new IOException("cannot install content db");
        write(stamp, wanted);
        if (p != null) p.onProgress(100);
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
