package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.BooksActivity;
import com.elaraby.hadith.ChaptersActivity;
import com.elaraby.hadith.HadithListActivity;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** Do the two collections actually open: books, a chapter, and the hadiths inside it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BooksShots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2340);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name);
    }

    private int rows(Activity a) {
        ListView lv = find(a.getWindow().getDecorView());
        return lv == null ? -1 : lv.getAdapter() == null ? -2 : lv.getAdapter().getCount();
    }

    private ListView find(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test
    public void collectionsOpen() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        HadithRepository repo = HadithRepository.get(app);
        System.out.println("DIAG total=" + repo.total());
        List<HadithRepository.Kitab> bk = repo.kitabs("bukhari");
        List<HadithRepository.Kitab> ms = repo.kitabs("muslim");
        System.out.println("DIAG kitabs bukhari=" + bk.size() + " muslim=" + ms.size());
        if (!bk.isEmpty()) {
            System.out.println("DIAG first bukhari kitab=" + bk.get(0).n + " " + bk.get(0).title + " n=" + bk.get(0).count);
            List<HadithRepository.Bab> babs = repo.babs("bukhari", bk.get(0).n);
            System.out.println("DIAG babs in first bukhari kitab=" + babs.size()
                    + (babs.isEmpty() ? "" : " first=" + babs.get(0).n + " " + babs.get(0).title + " n=" + babs.get(0).count));
        }
        if (!ms.isEmpty()) System.out.println("DIAG first muslim kitab=" + ms.get(0).n + " " + ms.get(0).title + " n=" + ms.get(0).count);

        Intent b = new Intent(app, BooksActivity.class);
        b.putExtra(BooksActivity.EXTRA_COLL, "bukhari");
        ActivityController<BooksActivity> c1 = Robolectric.buildActivity(BooksActivity.class, b);
        c1.setup();
        ShadowLooper.idleMainLooper();
        System.out.println("DIAG bukhari book rows on screen=" + rows(c1.get()));
        shot(c1.get(), "96-books-bukhari");

        Intent ch = new Intent(app, ChaptersActivity.class);
        ch.putExtra(ChaptersActivity.EXTRA_COLL, "bukhari");
        ch.putExtra(ChaptersActivity.EXTRA_KITAB, bk.size() > 1 ? bk.get(1).n : 1);
        ch.putExtra(ChaptersActivity.EXTRA_TITLE, bk.size() > 1 ? bk.get(1).title : "بدء الوحي");
        ActivityController<ChaptersActivity> c2 = Robolectric.buildActivity(ChaptersActivity.class, ch);
        c2.setup();
        ShadowLooper.idleMainLooper();
        System.out.println("DIAG chapter rows on screen=" + rows(c2.get()));
        shot(c2.get(), "97-chapters-bukhari");

        // the kitab that has no باب at all goes straight to its hadiths
        Intent hl = new Intent(app, HadithListActivity.class);
        hl.putExtra(HadithListActivity.EXTRA_COLL, "bukhari");
        hl.putExtra(HadithListActivity.EXTRA_KITAB, bk.isEmpty() ? 1 : bk.get(0).n);
        hl.putExtra(HadithListActivity.EXTRA_BAB, 0);
        hl.putExtra(HadithListActivity.EXTRA_TITLE, bk.isEmpty() ? "بدء الوحي" : bk.get(0).title);
        ActivityController<HadithListActivity> c4 = Robolectric.buildActivity(HadithListActivity.class, hl);
        c4.setup();
        ShadowLooper.idleMainLooper();
        System.out.println("DIAG hadith rows in untitled kitab=" + rows(c4.get()));
        shot(c4.get(), "97b-hadiths-bukhari");

        Intent m = new Intent(app, BooksActivity.class);
        m.putExtra(BooksActivity.EXTRA_COLL, "muslim");
        ActivityController<BooksActivity> c3 = Robolectric.buildActivity(BooksActivity.class, m);
        c3.setup();
        ShadowLooper.idleMainLooper();
        System.out.println("DIAG muslim book rows on screen=" + rows(c3.get()));
        shot(c3.get(), "98-books-muslim");
    }
}
