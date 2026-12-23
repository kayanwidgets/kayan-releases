package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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
 * The results screen as it stands with the keyboard up: the same activity, measured at the
 * height a 892dp phone keeps once the keyboard takes its share (~330dp), so what is drawn is
 * exactly what would be left above the keyboard.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SearchKbShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        i.putExtra(SearchActivity.EXTRA_QUERY, "الصلاة");
        SearchActivity a = launch(SearchActivity.class, i, ThemeManager.LIGHT);
        for (int k = 0; k < 6; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(300);
        }
        ShadowLooper.idleMainLooper();
        shoot(a, "SRCH-kb-open", 1440);
        shoot(a, "SRCH-kb-open-tight", 1200);

        // a long query: the whole thing must be readable, to its last letter
        Intent j = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        j.putExtra(SearchActivity.EXTRA_QUERY, "الصلاة على النبي محمد صلى الله عليه وسلم");
        SearchActivity b = launch(SearchActivity.class, j, ThemeManager.LIGHT);
        for (int k = 0; k < 6; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(300);
        }
        ShadowLooper.idleMainLooper();
        shoot(b, "SRCH-kb-long", 1440);
    }

    private void shoot(SearchActivity a, String name, int height) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, height);
        Bitmap bmp = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        int[] px = new int[bmp.getWidth() * bmp.getHeight()];
        bmp.getPixels(px, 0, bmp.getWidth(), 0, 0, bmp.getWidth(), bmp.getHeight());
        int dark = 0, x0 = 420, x1 = 1020, y0 = 165, y1 = 305;
        for (int y = y0; y < y1 && y < bmp.getHeight(); y++) {
            for (int x = x0; x < x1; x++) {
                int c = px[y * bmp.getWidth() + x];
                int lum = ((c >> 16 & 0xff) + (c >> 8 & 0xff) + (c & 0xff)) / 3;
                if (lum < 120) dark++;
            }
        }
        System.out.println("KB shot " + name + " at " + height + " darkPixelsInField=" + dark);
    }
}
