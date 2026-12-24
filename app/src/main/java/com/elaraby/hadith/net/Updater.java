package com.elaraby.hadith.net;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.database.Cursor;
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

    // The download itself is handed to the system's DownloadManager: it survives this app being
    // closed or killed, it resumes a cut connection from the byte it reached (Range on its own
    // partial file, kept on disk), it retries with backoff without asking anyone, and it shows
    // one notification instead of a dialog that comes back every launch.
    private static final String KEY_DL_ID = "update_dl_id";
    private static final String KEY_DL_VC = "update_dl_vc";
    private static final String KEY_DL_SHA = "update_dl_sha";
    private static final String KEY_DL_SIZE = "update_dl_size";

    /** true while a download for a newer version is queued or running */
    public static boolean downloading(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long id = p.getLong(KEY_DL_ID, -1L);
        if (id < 0) return false;
        int st = statusOf(c, id);
        return st == DownloadManager.STATUS_RUNNING || st == DownloadManager.STATUS_PENDING
                || st == DownloadManager.STATUS_PAUSED;
    }

    /** the version code a running download is fetching, or 0 */
    public static int downloadingVersion(Context c) {
        if (!downloading(c)) return 0;
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_DL_VC, 0);
    }

    private static int statusOf(Context c, long id) {
        try {
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return -1;
            try (Cursor cur = dm.query(new DownloadManager.Query().setFilterById(id))) {
                if (cur == null || !cur.moveToFirst()) return -1;
                return cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            }
        } catch (Throwable t) {
            return -1;
        }
    }

    /** bytes already on disk for this system download, and its total; -1 when unknown */
    private static long[] progressOf(Context c, long id) {
        try {
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return null;
            try (Cursor cur = dm.query(new DownloadManager.Query().setFilterById(id))) {
                if (cur == null || !cur.moveToFirst()) return null;
                long got = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                long total = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                return new long[]{got, total};
            }
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Queues the APK once per version. A second call while that version is already downloading
     * returns the same system download instead of starting another one.
     */
    private static long enqueue(Context app, Info info, File target) {
        SharedPreferences p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long old = p.getLong(KEY_DL_ID, -1L);
        if (old >= 0 && p.getInt(KEY_DL_VC, 0) == info.versionCode) {
            int st = statusOf(app, old);
            if (st == DownloadManager.STATUS_RUNNING || st == DownloadManager.STATUS_PENDING
                    || st == DownloadManager.STATUS_PAUSED) return old;
        }
        try {
            File dir = target.getParentFile();
            if (dir != null && dir.exists()) {
                File[] stale = dir.listFiles();
                if (stale != null) for (File f : stale) if (!f.equals(target)) f.delete();
            }
            if (target.exists()) target.delete();
            DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return -1L;
            String rel = "updates/" + target.getName();
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(info.url))
                    .setTitle(app.getString(R.string.update_available))
                    .setDescription(app.getString(R.string.update_message, info.versionName))
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(false)
                    .setDestinationInExternalFilesDir(app, null, rel);
            long id = dm.enqueue(r);
            p.edit().putLong(KEY_DL_ID, id)
                    .putInt(KEY_DL_VC, info.versionCode)
                    .putString(KEY_DL_SHA, info.sha256)
                    .putLong(KEY_DL_SIZE, info.size).apply();
            return id;
        } catch (Throwable t) {
            return -1L;
        }
    }

    /**
     * Downloads the APK with the system downloader, checks its sha256, then leaves it ready for
     * the installer. A cut connection does not fail the update: the system resumes the bytes it
     * already has, and if this app is closed the download carries on without it.
     */
    public static void download(final Context app, final Info info, final DownloadCallback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            File target = apkFile(app, info.versionCode);
            String error = null;
            File done = null;
            if (target == null) {
                error = ERR_FILE;
            } else if (target.exists() && isGood(target, info)) {
                done = target;
            } else if (!hasRoom(target, info.size)) {
                error = ERR_SPACE;
            } else {
                long id = enqueue(app, info, target);
                if (id < 0) {
                    error = ERR_FILE;
                } else {
                    int failedOnce = 0;
                    while (true) {
                        int st = statusOf(app, id);
                        if (st == DownloadManager.STATUS_SUCCESSFUL) break;
                        if (st == -1) { error = ERR_FILE; break; }
                        if (st == DownloadManager.STATUS_FAILED) {
                            // the system gave up (a server refusal, not a dropped line). One more
                            // queue from the top; the sha check below still guards the result.
                            if (failedOnce++ >= 1) { error = ERR_HTTP; break; }
                            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                                    .remove(KEY_DL_ID).apply();
                            id = enqueue(app, info, target);
                            if (id < 0) { error = ERR_FILE; break; }
                            continue;
                        }
                        long[] pr = progressOf(app, id);
                        if (pr != null) {
                            final int pct = pr[1] > 0 ? (int) Math.min(100, pr[0] * 100 / pr[1]) : -1;
                            main.post(() -> cb.onProgress(pct));
                        }
                        try {
                            Thread.sleep(700L);
                        } catch (InterruptedException ie) {
                            break;
                        }
                    }
                    if (error == null) {
                        if (!target.exists()) error = ERR_FILE;
                        else if (!isGood(target, info)) {
                            // a corrupt file must not be offered again: drop it so the next
                            // attempt starts clean rather than failing the sha forever
                            target.delete();
                            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                                    .remove(KEY_DL_ID).remove(KEY_DL_VC).apply();
                            error = ERR_SHA;
                        } else {
                            done = target;
                        }
                    }
                }
            }
            final File fd = done;
            final String fe = error;
            main.post(() -> cb.onDone(fd, fe));
        }, "update-download").start();
    }

    private static boolean isGood(File f, Info info) {
        try {
            if (!f.exists() || f.length() == 0) return false;
            if (info.size > 0 && f.length() != info.size) return false;
            return info.sha256.isEmpty() || info.sha256.equalsIgnoreCase(sha256(f));
        } catch (Exception e) {
            return false;
        }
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
        // already fetching this very version: do not ask again, just show how far it got
        if (downloading(a) && downloadingVersion(a) == info.versionCode) {
            downloadAndInstall(a, info);
            return;
        }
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

    /**
     * Called from every screen's onResume: an APK the system downloaded while the app was closed
     * is picked up here, and an install whose permission was just granted is finished.
     */
    public static void resumePending(Activity a) {
        if (a == null || a.isFinishing()) return;
        if (pendingApk == null) adoptFinishedDownload(a);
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

    /** a system download that finished while this app was closed, checked and offered once */
    private static void adoptFinishedDownload(Activity a) {
        SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long id = p.getLong(KEY_DL_ID, -1L);
        if (id < 0) return;
        int vc = p.getInt(KEY_DL_VC, 0);
        if (vc <= 0 || vc <= currentVersionCode(a)) {
            p.edit().remove(KEY_DL_ID).remove(KEY_DL_VC).apply();
            return;
        }
        if (statusOf(a, id) != DownloadManager.STATUS_SUCCESSFUL) return;
        File f = apkFile(a, vc);
        Info info = new Info();
        info.versionCode = vc;
        info.sha256 = p.getString(KEY_DL_SHA, "");
        info.size = p.getLong(KEY_DL_SIZE, 0L);
        p.edit().remove(KEY_DL_ID).remove(KEY_DL_VC).apply();
        if (f == null || !isGood(f, info)) {
            if (f != null) f.delete();
            return;
        }
        pendingApk = f;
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
