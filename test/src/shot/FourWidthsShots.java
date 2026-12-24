package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.util.DisplayMetrics;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarActivity;
import com.elaraby.hadith.AdhkarListActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/** The same two screens at the four widths he asked for, each rendered at its own density. */
@RunWith(RobolectricTestRunner.class)
public class FourWidthsShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void render(android.app.Activity a, String name) throws Exception {
        DisplayMetrics dm = ApplicationProvider.getApplicationContext().getResources()
                .getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("WIDTH " + name + " px=" + w + "x" + h);
    }

    private void both(String tag) throws Exception {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarListActivity.class);
        i.putExtra(AdhkarListActivity.EXTRA_FILTER, "morning");
        i.putExtra(AdhkarListActivity.EXTRA_TITLE, "أذكار الصباح");
        render(launch(AdhkarListActivity.class, i, "light"), "W" + tag + "-list");
        render(launch(AdhkarActivity.class, null, "light"), "W" + tag + "-library");
        render(launch(AdhkarActivity.class, null, "dark"), "W" + tag + "-library-dark");
    }

    @Test @Config(sdk = 33, qualifiers = "w320dp-h640dp-mdpi") public void w320() throws Exception { both("320"); }
    @Test @Config(sdk = 33, qualifiers = "w360dp-h740dp-xhdpi") public void w360() throws Exception { both("360"); }
    @Test @Config(sdk = 33, qualifiers = "w393dp-h830dp-xxhdpi") public void w393() throws Exception { both("393"); }
    @Test @Config(sdk = 33, qualifiers = "w412dp-h915dp-xxhdpi") public void w412() throws Exception { both("412"); }
}
