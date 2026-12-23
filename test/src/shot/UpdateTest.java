package shot;

import android.content.Context;
import android.os.Looper;

import com.elaraby.hadith.net.ApkProvider;
import com.elaraby.hadith.net.Updater;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Exercises the real updater against the live manifest and the live APK on GitHub. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
public class UpdateTest {

    private static void pump(CountDownLatch latch, long ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (latch.getCount() > 0 && System.currentTimeMillis() < end) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(50);
        }
    }

    @Test
    public void checkAndDownload() throws Exception {
        Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        System.out.println("DIAG enabled=" + Updater.enabled()
                + " current=" + Updater.currentVersionCode(ctx));

        final CountDownLatch l1 = new CountDownLatch(1);
        final AtomicReference<Updater.Info> info = new AtomicReference<>();
        final AtomicReference<String> err = new AtomicReference<>();
        Updater.check(ctx, (i, e) -> {
            info.set(i);
            err.set(e);
            l1.countDown();
        });
        pump(l1, 40000);
        if (info.get() == null) {
            System.out.println("DIAG check FAILED err=" + err.get());
            throw new AssertionError("manifest fetch failed: " + err.get());
        }
        Updater.Info i = info.get();
        System.out.println("DIAG manifest versionCode=" + i.versionCode + " name=" + i.versionName
                + " size=" + i.size + " sha=" + i.sha256.substring(0, 12) + "… url=" + i.url);
        if (i.versionCode != 13) throw new AssertionError("unexpected versionCode " + i.versionCode);
        if (!i.sha256.equals("b0ff108b40b77785f1dd4b619db1cd889adb9ff1d55a774315799ec5bb29384f"))
            throw new AssertionError("manifest sha256 is not the published APK: " + i.sha256);
        if (i.size != 44221864L) throw new AssertionError("manifest size " + i.size);

        final CountDownLatch l2 = new CountDownLatch(1);
        final AtomicReference<File> apk = new AtomicReference<>();
        final AtomicReference<String> derr = new AtomicReference<>();
        final AtomicInteger lastPct = new AtomicInteger(-1);
        Updater.download(ctx, i, new Updater.DownloadCallback() {
            @Override public void onProgress(int percent) {
                lastPct.set(percent);
            }

            @Override public void onDone(File f, String e) {
                apk.set(f);
                derr.set(e);
                l2.countDown();
            }
        });
        pump(l2, 90000);
        if (apk.get() == null) {
            System.out.println("DIAG download FAILED err=" + derr.get());
            throw new AssertionError("download failed: " + derr.get());
        }
        File f = apk.get();
        System.out.println("DIAG downloaded " + f.getAbsolutePath() + " bytes=" + f.length()
                + " lastPct=" + lastPct.get());

        byte[] head = new byte[4];
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
            if (in.read(head) != 4) throw new AssertionError("short read");
        }
        String magic = new String(head, "ISO-8859-1");
        System.out.println("DIAG magic=" + (int) head[0] + "," + (int) head[1] + "," + (int) head[2]
                + "," + (int) head[3] + " (zip is 80,75,3,4)");
        if (!(head[0] == 80 && head[1] == 75)) throw new AssertionError("not a zip/apk");

        ApkProvider p = Robolectric.buildContentProvider(ApkProvider.class).create().get();
        android.os.ParcelFileDescriptor pfd = p.openFile(ApkProvider.uriFor(f), "r");
        System.out.println("DIAG provider fd=" + (pfd != null ? pfd.getStatSize() : -1));
        if (pfd == null || pfd.getStatSize() != f.length()) throw new AssertionError("provider size");
        try { pfd.close(); } catch (Throwable ignored) { }

        System.out.println("DIAG canInstall=" + Updater.canInstall(
                Robolectric.buildActivity(android.app.Activity.class).setup().get()));
    }
}
