package shot;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.elaraby.hadith.data.ContentDb;
import com.elaraby.hadith.data.ContentPack;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The content pack path, exercised for real: an HTTP download, a size and sha256 check, an
 * "does it open and hold the right rows" check, and the swap. Three cases: a good pack
 * installs; a corrupted download is rejected and the installed database survives untouched;
 * a pack whose row count is wrong is rejected for the same reason.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class PackTest {

    private static final String BASE = "http://127.0.0.1:8731/";

    @Test
    public void goodPackInstalls() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File db = ContentDb.dbFile(app);
        db.getParentFile().mkdirs();
        makeDb(db, 1);
        String before = sha(db);

        ContentPack.Info info = info("good.db.gz", "good", 5);
        String err = run(app, info);
        System.out.println("PACK good: err=" + err
                + " rows=" + rows(db)
                + " appliedVersion=" + ContentPack.appliedVersion(app)
                + " replaced=" + !before.equals(sha(db)));
    }

    @Test
    public void corruptDownloadRejected() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File db = ContentDb.dbFile(app);
        db.getParentFile().mkdirs();
        makeDb(db, 1);
        String before = sha(db);

        // the bytes on the wire are not the bytes the manifest hashes
        ContentPack.Info info = info("bad.db.gz", "good", 5);
        String err = run(app, info);
        System.out.println("PACK corrupt: err=" + err
                + " rows=" + rows(db)
                + " appliedVersion=" + ContentPack.appliedVersion(app)
                + " untouched=" + before.equals(sha(db)));
    }

    @Test
    public void wrongRowCountRejected() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File db = ContentDb.dbFile(app);
        db.getParentFile().mkdirs();
        makeDb(db, 1);
        String before = sha(db);

        // a well-formed pack that is not the database it claims to be: 3 rows, manifest says 5
        ContentPack.Info info = info("wrongcount.db.gz", "wrong", 5);
        String err = run(app, info);
        System.out.println("PACK wrongcount: err=" + err
                + " rows=" + rows(db)
                + " appliedVersion=" + ContentPack.appliedVersion(app)
                + " untouched=" + before.equals(sha(db)));
    }

    private static ContentPack.Info info(String file, String key, int count) {
        ContentPack.Info i = new ContentPack.Info();
        i.packVersion = 2;
        i.version = "test";
        i.url = BASE + file;
        i.sha256 = System.getProperty(key + ".sha", "");
        i.size = Long.parseLong(System.getProperty(key + ".size", "0"));
        i.gzSha256 = System.getProperty(key + ".gzsha", "");
        i.gzSize = Long.parseLong(System.getProperty(key + ".gzsize", "0"));
        i.hadithCount = count;
        return i;
    }

    private static String run(Context app, ContentPack.Info info) throws Exception {
        final CountDownLatch done = new CountDownLatch(1);
        final String[] err = new String[1];
        ContentPack.download(app, info, (i, e) -> {
            err[0] = e;
            done.countDown();
        });
        // the download finishes on its own thread and posts back to the main looper, which is
        // paused in this harness: pump it while waiting
        long deadline = System.currentTimeMillis() + 25000;
        while (done.getCount() > 0 && System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            Thread.sleep(50);
        }
        if (done.getCount() > 0) return "timeout";
        return err[0];
    }

    private static void makeDb(File f, int rows) {
        if (f.exists()) f.delete();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("drop table if exists hadiths");
        db.execSQL("create table hadiths(id text, coll text, text_plain text)");
        for (int i = 0; i < rows; i++) {
            db.execSQL("insert into hadiths values(?,?,?)",
                    new Object[]{"bukhari:" + i, "bukhari", "قديم " + i});
        }
        db.close();
    }

    private static int rows(File f) {
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            android.database.Cursor c = db.rawQuery("select count(*) from hadiths", null);
            try {
                return c.moveToFirst() ? c.getInt(0) : -1;
            } finally {
                c.close();
            }
        } catch (Exception e) {
            return -1;
        } finally {
            if (db != null) db.close();
        }
    }

    private static String sha(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
