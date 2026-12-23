package shot;

import android.app.Activity;
import android.content.Intent;

import com.elaraby.hadith.BooksActivity;
import com.elaraby.hadith.ChaptersActivity;
import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** آخر المراجعة: البطاقة الرابعة على الشاشة، والكتب والأبواب في الوضع الليلي. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class FourthShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shotsF");

    private void write(Activity a, String name, int scrollY) throws Exception {
        android.view.View root = a.getWindow().getDecorView();
        int W = Integer.getInteger("shot.w", 1080), H = Integer.getInteger("shot.h", 2340);
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        android.widget.ScrollView sv = findScroll(root);
        if (sv != null && scrollY >= 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, scrollY == Integer.MAX_VALUE ? max : Math.min(scrollY, max));
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(W, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(H, android.view.View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
        }
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888);
        root.draw(new android.graphics.Canvas(bmp));
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name);
    }

    private android.widget.ScrollView findScroll(android.view.View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private <T extends Activity> T launch(Class<T> cls, Intent i, String mode) {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
        org.robolectric.android.controller.ActivityController<T> c =
                i == null ? Robolectric.buildActivity(cls) : Robolectric.buildActivity(cls, i);
        c.setup();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        return c.get();
    }

    @Test
    public void go() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        Intent d = new Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:5161");
        for (int off : new int[]{900, 1500, 2100}) {
            write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "F4-" + off, off);
        }
        write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "F4-light-bottom", Integer.MAX_VALUE);
        write(launch(HadithDetailActivity.class, d, ThemeManager.DARK), "F4-dark-bottom", Integer.MAX_VALUE);

        HadithRepository repo = HadithRepository.get(app);
        List<HadithRepository.Kitab> bk = repo.kitabs("bukhari");
        Intent b = new Intent(app, BooksActivity.class);
        b.putExtra(BooksActivity.EXTRA_COLL, "bukhari");
        write(launch(BooksActivity.class, b, ThemeManager.DARK), "F4-books-dark", -1);

        Intent ch = new Intent(app, ChaptersActivity.class);
        ch.putExtra(ChaptersActivity.EXTRA_COLL, "bukhari");
        ch.putExtra(ChaptersActivity.EXTRA_KITAB, bk.size() > 1 ? bk.get(1).n : 1);
        ch.putExtra(ChaptersActivity.EXTRA_TITLE, bk.size() > 1 ? bk.get(1).title : "بدء الوحي");
        write(launch(ChaptersActivity.class, ch, ThemeManager.DARK), "F4-chapters-dark", -1);
    }
}
