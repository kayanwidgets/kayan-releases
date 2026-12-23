package com.elaraby.hadith.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Content packs: the hadith, sharh and source text arriving as a downloaded database, so a
 * correction to the text never needs a new APK.
 *
 * A pack is the same SQLite file the app already ships. It is downloaded next to the installed
 * copy, checked for size and sha256 against its manifest, opened once to confirm it really is a
 * content database with rows in it, and only then renamed over the installed file. Until that
 * last rename the app keeps reading the copy it already has, so a failed, interrupted or
 * tampered download changes nothing. Offline, the app opens whatever pack it already holds.
 */
public final class ContentPack {

    public static final String[] MANIFEST_URLS = {
            "https://kayanwidgets.github.io/kayan-releases/content.json",
            "https://raw.githubusercontent.com/kayanwidgets/kayan-releases/main/hadith/content.json"
    };

    private static final String PREFS = "settings";
    private static final String KEY_APPLIED = "content_pack_version";
    private static final String KEY_CHECKED = "content_pack_checked_at";
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    public static final class Info {
        public int packVersion;
        public String version = "";
        public String url = "";
        public String sha256 = "";
        public long size = 0;
        public long gzSize = 0;
        public String gzSha256 = "";
        public int hadithCount = 0;
        public String notes = "";
    }

    public interface Callback {
        void onDone(Info info, String error);
    }

    private ContentPack() {
    }

    public static boolean enabled() {
        return MANIFEST_URLS.length > 0 && MANIFEST_URLS[0].startsWith("https://");
    }

    public static int appliedVersion(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_APPLIED, 0);
    }

    /** true when the installed database came from a pack, not from the APK's asset */
    public static boolean packInstalled(Context c) {
        return appliedVersion(c) > 0 && ContentDb.dbFile(c).exists();
    }

    public static void check(final Context app, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Info info = null;
            String error = null;
            for (String manifest : MANIFEST_URLS) {
                try {
                    info = fetch(manifest);
                    error = null;
                    break;
                } catch (Exception e) {
                    error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                }
            }
            final Info fi = info;
            final String fe = error;
            main.post(() -> cb.onDone(fi, fe));
        }, "content-pack-check").start();
    }

    private static Info fetch(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(15000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("Cache-Control", "no-cache");
        try {
            if (con.getResponseCode() != 200) throw new IOException("HTTP " + con.getResponseCode());
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line).append('\n');
            }
            JSONObject o = new JSONObject(sb.toString());
            Info i = new Info();
            i.packVersion = o.optInt("packVersion");
            i.version = o.optString("version", "");
            i.url = o.optString("url", "");
            i.sha256 = o.optString("sha256", "");
            i.size = o.optLong("size", 0);
            i.gzSize = o.optLong("gzSize", 0);
            i.gzSha256 = o.optString("gzSha256", "");
            i.hadithCount = o.optInt("hadithCount", 0);
            i.notes = o.optString("notes", "");
            if (i.packVersion <= 0 || i.url.isEmpty()) throw new IOException("bad manifest");
            return i;
        } finally {
            con.disconnect();
        }
    }

    /** The quiet daily check: says nothing, downloads nothing he can see, applies on next launch. */
    public static void autoCheck(final Context app) {
        if (!enabled()) return;
        final SharedPreferences p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long last = p.getLong(KEY_CHECKED, 0L);
        if (last > 0 && now - last < DAY_MS && now >= last) return;
        p.edit().putLong(KEY_CHECKED, now).apply();
        check(app, (info, error) -> {
            if (error != null || info == null) return;
            if (info.packVersion <= appliedVersion(app)) return;
            download(app, info, null);
        });
    }

    /**
     * Downloads to a .part file with resume, verifies it, then swaps it in. The installed
     * database is untouched until every check has passed.
     */
    public static void download(final Context app, final Info info, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            String error = null;
            File db = ContentDb.dbFile(app);
            File part = new File(db.getPath() + ".part");
            File gz = new File(db.getPath() + ".gz.part");
            try {
                File parent = db.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                if (!fetchWithResume(info, gz)) {
                    error = "download";
                } else if (!info.gzSha256.isEmpty()
                        && !info.gzSha256.equalsIgnoreCase(sha256(gz))) {
                    gz.delete();
                    error = "gz-sha";
                } else if (!gunzip(gz, part)) {
                    gz.delete();
                    part.delete();
                    error = "unzip";
                } else if (!info.sha256.isEmpty() && !info.sha256.equalsIgnoreCase(sha256(part))) {
                    part.delete();
                    error = "sha";
                } else if (info.size > 0 && part.length() != info.size) {
                    part.delete();
                    error = "size";
                } else if (!opens(part, info.hadithCount)) {
                    part.delete();
                    error = "content";
                } else if (!swap(db, part)) {
                    error = "file";
                } else {
                    app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putInt(KEY_APPLIED, info.packVersion).apply();
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final String fe = error;
            if (cb != null) main.post(() -> cb.onDone(fe == null ? info : null, fe));
        }, "content-pack-download").start();
    }

    private static boolean fetchWithResume(Info info, File part) throws IOException {
        long have = part.exists() ? part.length() : 0;
        long want = info.gzSize > 0 ? info.gzSize : info.size;
        if (want > 0 && have > want) {
            part.delete();
            have = 0;
        }
        if (want > 0 && have == want) return true;
        HttpURLConnection con = (HttpURLConnection) new URL(info.url).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("Accept-Encoding", "identity");
        if (have > 0) con.setRequestProperty("Range", "bytes=" + have + "-");
        try {
            int code = con.getResponseCode();
            if (code == 416) {
                part.delete();
                return false;
            }
            if (code != 200 && code != 206) return false;
            boolean append = code == 206 && have > 0;
            try (InputStream in = con.getInputStream();
                 FileOutputStream out = new FileOutputStream(part, append)) {
                byte[] buf = new byte[128 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.flush();
            }
            return want <= 0 || part.length() == want;
        } finally {
            con.disconnect();
        }
    }

    /** the pack travels gzipped: 214 MB of text is 38 MB on the wire */
    private static boolean gunzip(File gz, File out) {
        try (java.util.zip.GZIPInputStream in =
                     new java.util.zip.GZIPInputStream(new FileInputStream(gz), 1 << 20);
             FileOutputStream o = new FileOutputStream(out)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            o.flush();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            gz.delete();
        }
    }

    /** a pack must be a readable content database, not just the right number of bytes */
    private static boolean opens(File f, int expectedHadith) {
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            try (android.database.Cursor c = db.rawQuery("select count(*) from hadiths", null)) {
                if (!c.moveToFirst()) return false;
                long n = c.getLong(0);
                return expectedHadith <= 0 || n == expectedHadith;
            }
        } catch (Exception e) {
            return false;
        } finally {
            if (db != null) try { db.close(); } catch (Exception ignored) {}
        }
    }

    private static boolean swap(File db, File part) {
        File old = new File(db.getPath() + ".old");
        if (old.exists()) old.delete();
        if (db.exists() && !db.renameTo(old)) return false;
        if (!part.renameTo(db)) {
            if (old.exists()) old.renameTo(db);      // put back what worked
            return false;
        }
        old.delete();
        return true;
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[128 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
