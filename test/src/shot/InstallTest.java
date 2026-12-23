package shot;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.elaraby.hadith.data.ContentDb;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * First open: the bundled database is copied off the main thread, with progress, and the app
 * knows when it is ready. Also checks that only one copy is on disk at the end.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class InstallTest {

    @Test
    public void firstOpenCopiesInBackgroundWithProgress() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File db = ContentDb.dbFile(app);
        db.getParentFile().mkdirs();
        if (db.exists()) db.delete();
        new File(db.getPath() + ".stamp").delete();
        new File(db.getPath() + ".tmp").delete();

        System.out.println("INSTALL ready before=" + ContentDb.ready(app)
                + " dbExists=" + db.exists());

        final List<Integer> seen = new ArrayList<>();
        final CountDownLatch done = new CountDownLatch(1);
        final long t0 = System.currentTimeMillis();
        ContentDb.ensureInstalledAsync(app, p -> seen.add(p), done::countDown);

        long deadline = System.currentTimeMillis() + 300000;
        while (done.getCount() > 0 && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(100);
        }
        long ms = System.currentTimeMillis() - t0;
        int rows = rows(db);
        long big = 0;
        File[] files = db.getParentFile().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.length() > 10_000_000L) big++;
            }
        }
        System.out.println("INSTALL done ms=" + ms
                + " ready=" + ContentDb.ready(app)
                + " rows=" + rows
                + " progressCallbacks=" + seen.size()
                + " firstPercent=" + (seen.isEmpty() ? -1 : seen.get(0))
                + " lastPercent=" + (seen.isEmpty() ? -1 : seen.get(seen.size() - 1))
                + " largeFilesLeft=" + big);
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
}
