package shot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;

import com.elaraby.hadith.net.Updater;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Proves the updater survives a connection that dies mid-download: the first response is cut
 * off on purpose, the retry asks for the rest with a Range header, and the finished file must
 * match the sha256 in the manifest.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
public class UpdaterResumeTest {

    private static String sha(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(f)) {
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) > 0) md.update(b, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    @Test public void aDroppedConnectionIsResumedAndFinishes() throws Exception {
        // a fake APK: 1.5 MB of random bytes
        File src = File.createTempFile("fake-apk", ".bin");
        byte[] data = new byte[1500000];
        new Random(7).nextBytes(data);
        try (FileOutputStream o = new FileOutputStream(src)) {
            o.write(data);
        }
        final String want = sha(src);

        final AtomicInteger requests = new AtomicInteger();
        final AtomicInteger rangedRequests = new AtomicInteger();
        final ServerSocket srv = new ServerSocket(0, 4, java.net.InetAddress.getByName("127.0.0.1"));
        Thread server = new Thread(() -> {
            try {
                while (true) {
                    final Socket so = srv.accept();
                    new Thread(() -> serve(so, data, requests, rangedRequests)).start();
                }
            } catch (Exception ignored) {
            }
        }, "fake-apk-server");
        server.setDaemon(true);
        server.start();
        int port = srv.getLocalPort();

        Updater.Info info = new Updater.Info();
        info.versionCode = 999;
        info.versionName = "0.0.0-test";
        info.url = "http://127.0.0.1:" + port + "/apk";
        info.sha256 = want;
        info.size = data.length;

        final CountDownLatch done = new CountDownLatch(1);
        final File[] got = new File[1];
        final String[] err = new String[1];
        Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        Updater.download(ctx, info, new Updater.DownloadCallback() {
            @Override public void onProgress(int percent) { }
            @Override public void onDone(File apk, String error) {
                got[0] = apk;
                err[0] = error;
                done.countDown();
            }
        });

        long deadline = System.currentTimeMillis() + 60000;
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            if (done.await(50, TimeUnit.MILLISECONDS)) break;
        }
        srv.close();

        System.out.println("requests=" + requests.get() + " ranged=" + rangedRequests.get()
                + " error=" + err[0]);
        assertTrue("callback never came back", done.getCount() == 0);
        assertEquals("download should have finished", null, err[0]);
        assertNotNull("no file", got[0]);
        assertEquals("sha must match the manifest", want, sha(got[0]));
        assertEquals("file length must match", data.length, got[0].length());
        assertTrue("the retry must have used a Range request", rangedRequests.get() >= 1);
        assertTrue("there must have been more than one request", requests.get() >= 2);
        System.out.println("PASS: aborted download resumed and verified");
    }

    /** one hand-written HTTP response; the first one is cut off on purpose */
    private static void serve(Socket so, byte[] data, AtomicInteger requests, AtomicInteger ranged) {
        try {
            java.io.BufferedReader in = new java.io.BufferedReader(
                    new java.io.InputStreamReader(so.getInputStream(), "ISO-8859-1"));
            String line = in.readLine();
            if (line == null) { so.close(); return; }
            long start = 0;
            String h;
            while ((h = in.readLine()) != null && !h.isEmpty()) {
                if (h.toLowerCase().startsWith("range:")) {
                    String v = h.substring(6).trim().replace("bytes=", "");
                    v = v.substring(0, v.indexOf('-'));
                    start = Long.parseLong(v.trim());
                    ranged.incrementAndGet();
                }
            }
            int n = requests.incrementAndGet();
            OutputStream out = so.getOutputStream();
            String head;
            if (start > 0) {
                head = "HTTP/1.1 206 Partial Content\r\nContent-Length: " + (data.length - start)
                        + "\r\nContent-Range: bytes " + start + "-" + (data.length - 1) + "/"
                        + data.length + "\r\nConnection: close\r\n\r\n";
            } else {
                head = "HTTP/1.1 200 OK\r\nContent-Length: " + data.length
                        + "\r\nConnection: close\r\n\r\n";
            }
            out.write(head.getBytes("ISO-8859-1"));
            if (n == 1) {
                out.write(data, 0, 600000);   // then the connection dies
                out.flush();
                so.setSoLinger(true, 0);
                so.close();
                return;
            }
            out.write(data, (int) start, data.length - (int) start);
            out.flush();
            so.close();
        } catch (Exception ignored) {
        }
    }
}
