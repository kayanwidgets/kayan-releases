package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/**
 * One query from a UTF-8 file, run through the real search, screen captured after it settles,
 * optionally scrolled down to the chapter-derived rows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SearchCountShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        String q = new String(java.nio.file.Files.readAllBytes(
                new File(System.getProperty("qfile", "/tmp/q.txt")).toPath()),
                java.nio.charset.StandardCharsets.UTF_8).trim();
        String tag = System.getProperty("tag", "Q");
        int scrollTo = Integer.parseInt(System.getProperty("scrollTo", "-1"));
        int height = Integer.parseInt(System.getProperty("height", "2340"));
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        i.putExtra(SearchActivity.EXTRA_QUERY, q);
        SearchActivity a = launch(SearchActivity.class, i, ThemeManager.LIGHT);
        for (int k = 0; k < 20; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(200);
        }
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, height);
        if (scrollTo >= 0) {
            ListView lv = findList(root);
            if (lv != null) {
                lv.setSelection(scrollTo);
                ShadowLooper.idleMainLooper();
                Thread.sleep(300);
                root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, 1080, 2340);
            } else {
                System.out.println("no ListView found");
            }
        }
        Bitmap bmp = Bitmap.createBitmap(1080, height, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, "COUNT-" + tag + ".png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        System.out.println("count shot " + tag + " scrollTo=" + scrollTo);
    }

    private static ListView findList(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView l = findList(g.getChildAt(i));
                if (l != null) return l;
            }
        }
        return null;
    }
}
