package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.SourcesActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** The sources screen, laid out tall enough to see the whole page in one picture. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SourcesShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        SourcesActivity a = launch(SourcesActivity.class, null, ThemeManager.LIGHT);
        for (int k = 0; k < 5; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(200);
        }
        View root = a.getWindow().getDecorView();
        int h = Integer.parseInt(System.getProperty("height", "4200"));
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, h);
        Bitmap bmp = Bitmap.createBitmap(1080, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, "SOURCES.png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        System.out.println("sources shot ok");
    }
}
