package shot;

import android.content.Context;
import android.graphics.Bitmap;
import android.database.sqlite.SQLiteDatabase;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.share.ShareCard;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** The share card for the longest hadiths: how many pages, and what a page looks like. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SharePagesTest {

    @Test
    public void longestHadithsSplitIntoReadablePages() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        HadithRepository repo = HadithRepository.get(c);
        SQLiteDatabase db = SQLiteDatabase.openDatabase(
                com.elaraby.hadith.data.ContentDb.dbFile(c).getPath(), null,
                SQLiteDatabase.OPEN_READONLY);
        android.database.Cursor cur = db.rawQuery(
                "SELECT id, length(text) l FROM hadiths ORDER BY l DESC LIMIT 8", null);
        int saved = 0;
        try {
            while (cur.moveToNext()) {
                String id = cur.getString(0);
                int len = cur.getInt(1);
                Hadith h = repo.get(id);
                if (h == null) continue;
                List<Bitmap> pages = ShareCard.buildPages(c, h);
                Bitmap p0 = pages.get(0);
                System.out.println("SHARE " + id + " chars=" + len + " pages=" + pages.size()
                        + " pageSize=" + p0.getWidth() + "x" + p0.getHeight()
                        + " px(10,10)=" + Integer.toHexString(p0.getPixel(10, 10))
                        + " px(mid)=" + Integer.toHexString(p0.getPixel(p0.getWidth() / 2,
                                                             p0.getHeight() / 2)));
                if (saved < 2) {
                    for (int p = 0; p < Math.min(2, pages.size()); p++) {
                        File f = new File("/downloads/share-" + saved + "-p" + (p + 1) + ".png");
                        try (FileOutputStream out = new FileOutputStream(f)) {
                            pages.get(p).compress(Bitmap.CompressFormat.PNG, 100, out);
                        }
                    }
                    saved++;
                }
            }
        } finally {
            cur.close();
            db.close();
        }
    }
}
