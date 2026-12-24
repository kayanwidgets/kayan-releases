package com.elaraby.hadith.net;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import com.elaraby.hadith.R;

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
 * Nothing here runs unless MANIFEST_URLS points at a real manifest.
 */
public final class Updater {

    /**
     * The manifest the app asks for the newest release; empty means the updater is off.
     *
     * This repository is the owner's own (created for him and run for him), confirmed on
     * 23 December, so the updater is on. The sha256 in that manifest is served from the same
     * repository, so it protects against a corrupted or truncated download, not against the
     * repository itself being changed by whoever controls it.
     */
    /**
     * Two addresses for the same small file, tried in order. The site is the fast one; the raw
     * file on the repo's main branch is the same manifest and stays reachable if the site ever
     * stops serving. Either one alone would leave a single point of failure in the only path
     * this app has for updating itself.
     */
    public static final String[] MANIFEST_URLS = {
            // raw first: it changes the moment the manifest is committed, while the Pages site
            // can serve an old copy until its build finishes
            "https://raw.githubusercontent.com/kayanwidgets/kayan-releases/main/hadith/update.json",
            "https://kayanwidgets.github.io/kayan-releases/update.json"
    };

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
        return MANIFEST_URLS.length > 0 && MANIFEST_URLS[0].startsWith("https://");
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
            // ask every address and keep the newest one, so one stale copy can never hide a
            // release the other already has
            for (String manifest : MANIFEST_URLS) {
                try {
                    Info i = fetch(manifest);
                    if (info == null || i.versionCode > info.versionCode) info = i;
                    error = null;
                } catch (Exception e) {
                    error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                }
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
        File base = c.getExternalFilesDir(null);
        if (base == null) base = c.getFilesDir();
        if (base == null) return null;
        File dir = new File(base, "updates");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "hadith-" + versionCode + ".apk");
    }

    // Error tokens handed to the screen, which turns them into Arabic it can act on.
    public static final String ERR_NET = "@net";
    public static final String ERR_HTTP = "@http";
    public static final String ERR_SHA = "@sha";
    public static final String ERR_SPACE = "@space";
    public static final String ERR_FILE = "@file";

    /** progress value meaning "the connection dropped, trying again from where it stopped" */
    public static final int PROGRESS_RETRY = -2;

    private static final int MAX_TRIES = 5;

    /**
     * Downloads with resume into a .part file, checks the sha256, then renames into place.
     * A dropped connection does not fail the update: the bytes already on disk stay, and the
     * next attempt asks the server for the rest of the file only.
     */
    public static void download(final Context app, final Info info, final DownloadCallback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            File target = apkFile(app, info.versionCode);
            String error = null;
            File done = null;
            if (target == null) {
                error = ERR_FILE;
            } else {
                File part = new File(target.getPath() + ".part");
                try {
                    if (target.exists() && info.size > 0 && target.length() == info.size
                            && (info.sha256.isEmpty()
                            || info.sha256.equalsIgnoreCase(sha256(target)))) {
                        done = target;
                    } else if (!hasRoom(target, info.size)) {
                        error = ERR_SPACE;
                    } else {
                        error = fetchWithRetry(info, target, part, main, cb);
                        if (error == null) done = target;
                    }
                } catch (Exception e) {
                    error = ERR_NET;
                }
            }
            final File fd = done;
            final String fe = error;
            main.post(() -> cb.onDone(fd, fe));
        }, "update-download").start();
    }

    /** one attempt after another, each resuming the .part left by the one before it */
    private static String fetchWithRetry(Info info, File target, File part,
                                         Handler main, DownloadCallback cb) {
        String last = ERR_NET;
        for (int attempt = 1; attempt <= MAX_TRIES; attempt++) {
            try {
                long have = part.exists() ? part.length() : 0;
                if (info.size > 0 && have > info.size) { part.delete(); have = 0; }
                if (info.size > 0 && have == info.size) {
                    if (info.sha256.isEmpty() || info.sha256.equalsIgnoreCase(sha256(part))) {
                        return finish(part, target);
                    }
                    part.delete();
                    have = 0;
                }
                if (attempt > 1) {
                    main.post(() -> cb.onProgress(PROGRESS_RETRY));
                    Thread.sleep(700L * (attempt - 1));
                }
                HttpURLConnection con = (HttpURLConnection) new URL(info.url).openConnection();
                con.setConnectTimeout(15000);
                con.setReadTimeout(30000);
                con.setInstanceFollowRedirects(true);
                con.setRequestProperty("Accept-Encoding", "identity");
                con.setRequestProperty("Cache-Control", "no-cache");
                if (have > 0) con.setRequestProperty("Range", "bytes=" + have + "-");
                int code = con.getResponseCode();
                if (code == 416) {                 // the server will not resume: start clean
                    con.disconnect();
                    part.delete();
                    last = ERR_NET;
                    continue;
                }
                if (code != 200 && code != 206) {
                    con.disconnect();
                    last = code >= 500 ? ERR_NET : ERR_HTTP;
                    continue;
                }
                boolean append = code == 206 && have > 0;
                long total = info.size > 0 ? info.size
                        : con.getContentLengthLong() + (append ? have : 0);
                try (InputStream in = con.getInputStream();
                     FileOutputStream out = new FileOutputStream(part, append)) {
                    byte[] buf = new byte[64 * 1024];
                    long got = append ? have : 0;
                    int prev = Integer.MIN_VALUE;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        got += n;
                        int pct = total > 0 ? (int) Math.min(100, got * 100 / total) : -1;
                        if (pct != prev) {
                            prev = pct;
                            final int p = pct;
                            main.post(() -> cb.onProgress(p));
                        }
                    }
                    out.flush();
                }
                con.disconnect();
                long now = part.length();
                if (info.size > 0 && now < info.size) {   // the stream ended early, resume next time
                    last = ERR_NET;
                    continue;
                }
                if (!info.sha256.isEmpty() && !info.sha256.equalsIgnoreCase(sha256(part))) {
                    part.delete();
                    last = ERR_SHA;
                    continue;
                }
                return finish(part, target);
            } catch (Exception e) {
                last = ERR_NET;      // the .part stays: the next attempt continues from it
            }
        }
        return last;
    }

    private static String finish(File part, File target) {
        if (target.exists() && !target.delete()) return ERR_FILE;
        return part.renameTo(target) ? null : ERR_FILE;
    }

    /** true when there is room for the file plus a little slack */
    private static boolean hasRoom(File target, long size) {
        if (size <= 0) return true;
        try {
            android.os.StatFs st = new android.os.StatFs(target.getParentFile().getAbsolutePath());
            long free = st.getAvailableBytes();
            // a zero here means "could not read it", not "the phone is full": let the download try
            return free <= 0 || free > size + (5L * 1024 * 1024);
        } catch (Throwable t) {
            return true;
        }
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

    /** One check a day is enough: a launch must not turn into a request to GitHub. */
    private static final long DAY_MS = 24L * 60 * 60 * 1000;
    private static final String PREFS = "settings";
    private static final String KEY_CHECKED = "update_checked_at";

    /** An APK already downloaded and waiting for the install permission to be switched on. */
    private static File pendingApk;

    /**
     * The quiet launch check: at most once a day, off the main thread, and it says nothing at
     * all when there is no update or no connection. Only a newer version earns a dialog.
     */
    /** Told about a newer version so the screen can offer it its own way (a strip, not a dialog). */
    public interface FoundUpdate {
        void onNewer(Info info);
    }

    public static void autoCheck(final Activity a) {
        autoCheck(a, null);
    }

    public static void autoCheck(final Activity a, final FoundUpdate found) {
        if (!enabled() || a == null) return;
        final SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long last = p.getLong(KEY_CHECKED, 0L);
        if (last > 0 && now - last < DAY_MS && now >= last) return;
        p.edit().putLong(KEY_CHECKED, now).apply();
        final Activity host = a;
        check(host.getApplicationContext(), (info, error) -> {
            if (error != null || info == null) return;              // silent: nothing to say
            if (info.versionCode <= currentVersionCode(host)) return;
            if (host.isFinishing() || host.isDestroyed()) return;
            if (found != null) found.onNewer(info);
            else promptAndInstall(host, info);
        });
    }

    /** a newer version on the server: ask, then download and install */
    public static void promptAndInstall(final Activity a, final Info info) {
        if (a == null || a.isFinishing()) return;
        new AlertDialog.Builder(a)
                .setTitle(R.string.update_available)
                .setMessage(a.getString(R.string.update_message, info.versionName))
                .setPositiveButton(R.string.update_now, (d, w) -> downloadAndInstall(a, info))
                .setNegativeButton(R.string.update_later, null)
                .show();
    }

    /** Where a screen reports a download it started itself. */
    public interface InstallProgress {
        void onPercent(int percent);

        void onFailed(String message);
    }

    /**
     * Download the APK and hand it to the system installer from inside this app. The app is
     * the install source, so Android asks for "install unknown apps" once and every later
     * update is a single confirmation tap. Nothing here routes the file through a browser or
     * a file manager: that is what makes Android treat it as a new source and ask again.
     */
    public static void fetchAndInstall(final Activity a, final Info info,
                                       final InstallProgress cb) {
        download(a, info, new DownloadCallback() {
            @Override public void onProgress(int percent) {
                if (cb != null) cb.onPercent(percent);
            }

            @Override public void onDone(File apk, String error) {
                if (a.isFinishing()) return;
                if (error != null || apk == null) {
                    if (cb != null) cb.onFailed(errorText(a, error));
                    return;
                }
                if (!canInstall(a)) {
                    // the system will not take the APK yet: send him to that one row, keep the file
                    pendingApk = apk;
                    Toast.makeText(a, R.string.update_perm, Toast.LENGTH_LONG).show();
                    askInstallPermission(a);
                    return;
                }
                install(a, apk);
            }
        });
    }

    private static void downloadAndInstall(final Activity a, final Info info) {
        final AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle(R.string.update_available)
                .setMessage(a.getString(R.string.update_downloading, 0))
                .setCancelable(false)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        download(a, info, new DownloadCallback() {
            @Override public void onProgress(int percent) {
                if (a.isFinishing()) return;
                if (percent == PROGRESS_RETRY) {
                    dialog.setMessage(a.getString(R.string.update_reconnecting));
                } else if (percent >= 0) {
                    dialog.setMessage(a.getString(R.string.update_downloading, percent));
                }
            }

            @Override public void onDone(File apk, String error) {
                if (a.isFinishing()) return;
                dialog.dismiss();
                if (error != null || apk == null) {
                    new AlertDialog.Builder(a)
                            .setTitle(R.string.update_available)
                            .setMessage(errorText(a, error))
                            .setPositiveButton(R.string.update_retry, (d2, w2) -> downloadAndInstall(a, info))
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                    return;
                }
                if (!canInstall(a)) {
                    // the system will not take the APK yet: send him to that row, keep the file
                    pendingApk = apk;
                    Toast.makeText(a, R.string.update_perm, Toast.LENGTH_LONG).show();
                    askInstallPermission(a);
                    return;
                }
                install(a, apk);
            }
        });
    }

    /** Called from every screen's onResume: finishes an install whose permission was just granted. */
    public static void resumePending(Activity a) {
        if (pendingApk == null || a == null || a.isFinishing()) return;
        if (!pendingApk.exists()) {
            pendingApk = null;
            return;
        }
        if (!canInstall(a)) return;
        File apk = pendingApk;
        pendingApk = null;
        install(a, apk);
    }

    /** Turns the updater's cause into something he can act on, in Arabic. */
    public static String errorText(Activity a, String error) {
        if (error == null) return a.getString(R.string.update_err_net);
        switch (error) {
            case ERR_HTTP:
                return a.getString(R.string.update_err_http);
            case ERR_SHA:
                return a.getString(R.string.update_err_sha);
            case ERR_SPACE:
                return a.getString(R.string.update_err_space);
            case ERR_FILE:
                return a.getString(R.string.update_err_file);
            default:
                return a.getString(R.string.update_err_net);
        }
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
