package com.elaraby.hadith.net;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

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
 * The self updater: ask a small JSON for the newest release, compare version codes, download
 * the APK with resume, check its sha256, then hand it to the system installer.
 * Nothing here runs unless MANIFEST_URL points at a real manifest.
 */
public final class Updater {

    /**
     * The manifest the app asks for the newest release; empty means the updater is off.
     *
     * It is off in the shipped build on purpose: the previous value pointed at a GitHub
     * repository this project cannot vouch for, and an updater installs whatever APK that
     * manifest names. Put the owner's own manifest URL here to turn it back on.
     */
    public static final String MANIFEST_URL = "";

    public static final class Info {
        public int versionCode;
        public String versionName = "";
        public String url = "";
        public String sha256 = "";
        public long size = 0;
        public String notes = "";
    }

    public interface CheckCallback {
        void onDone(Info info, String error);
    }

    public interface DownloadCallback {
        void onProgress(int percent);

        void onDone(File apk, String error);
    }

    private Updater() {
    }

    public static boolean enabled() {
        return MANIFEST_URL != null && MANIFEST_URL.startsWith("https://");
    }

    public static int currentVersionCode(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    public static void check(final Context app, final CheckCallback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Info info = null;
            String error = null;
            try {
                info = fetch(MANIFEST_URL);
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final Info fi = info;
            final String fe = error;
            main.post(() -> cb.onDone(fi, fe));
        }, "update-check").start();
    }

    private static Info fetch(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(15000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("Accept", "application/json");
        con.setRequestProperty("Cache-Control", "no-cache");
        try {
            int code = con.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line).append('\n');
            }
            JSONObject o = new JSONObject(sb.toString());
            Info i = new Info();
            i.versionCode = o.optInt("versionCode");
            i.versionName = o.optString("versionName", "");
            i.url = o.optString("url", "");
            i.sha256 = o.optString("sha256", "");
            i.size = o.optLong("size", 0);
            i.notes = o.optString("notes", "");
            if (i.versionCode <= 0 || i.url.isEmpty()) throw new IOException("bad manifest");
            return i;
        } finally {
            con.disconnect();
        }
    }

    public static File apkFile(Context c, int versionCode) {
        File dir = new File(c.getExternalFilesDir(null), "updates");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "hadith-" + versionCode + ".apk");
    }

    /** Downloads with resume into a .part file, checks the sha256, then renames into place. */
    public static void download(final Context app, final Info info, final DownloadCallback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            File target = apkFile(app, info.versionCode);
            File part = new File(target.getPath() + ".part");
            String error = null;
            File done = null;
            try {
                if (target.exists() && info.size > 0 && target.length() == info.size
                        && (info.sha256.isEmpty() || info.sha256.equalsIgnoreCase(sha256(target)))) {
                    done = target;
                } else {
                    long have = part.exists() ? part.length() : 0;
                    HttpURLConnection con = (HttpURLConnection) new URL(info.url).openConnection();
                    con.setConnectTimeout(15000);
                    con.setReadTimeout(30000);
                    con.setInstanceFollowRedirects(true);
                    con.setRequestProperty("Accept-Encoding", "identity");
                    if (have > 0) con.setRequestProperty("Range", "bytes=" + have + "-");
                    int code = con.getResponseCode();
                    if (code != 200 && code != 206) throw new IOException("HTTP " + code);
                    boolean append = code == 206;
                    long total = info.size > 0 ? info.size
                            : con.getContentLengthLong() + (append ? have : 0);
                    try (InputStream in = con.getInputStream();
                         FileOutputStream out = new FileOutputStream(part, append)) {
                        byte[] buf = new byte[64 * 1024];
                        long got = append ? have : 0;
                        int last = -1;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                            got += n;
                            int pct = total > 0 ? (int) Math.min(100, got * 100 / total) : -1;
                            if (pct != last) {
                                last = pct;
                                final int p = pct;
                                main.post(() -> cb.onProgress(p));
                            }
                        }
                    }
                    con.disconnect();
                    if (!info.sha256.isEmpty() && !info.sha256.equalsIgnoreCase(sha256(part))) {
                        part.delete();
                        throw new IOException("checksum mismatch");
                    }
                    if (target.exists() && !target.delete()) throw new IOException("old file stuck");
                    if (!part.renameTo(target)) throw new IOException("cannot finish the file");
                    done = target;
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final File fd = done;
            final String fe = error;
            main.post(() -> cb.onDone(fd, fe));
        }, "update-download").start();
    }

    /** true when the system will let this app hand an APK to the installer right now */
    public static boolean canInstall(Activity a) {
        return Build.VERSION.SDK_INT < 26 || a.getPackageManager().canRequestPackageInstalls();
    }

    public static void askInstallPermission(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName())));
        } catch (Exception ignored) {
        }
    }

    public static void install(Activity a, File apk) {
        Uri uri = ApkProvider.uriFor(apk);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        a.startActivity(i);
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
