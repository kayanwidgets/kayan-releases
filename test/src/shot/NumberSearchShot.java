package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;

import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** البحث بالرقم التاني لرقم مطبوع برقمين: 6591 لازم يرجّع الحديث. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class NumberSearchShot extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1080, H = 2340;

    private void render(android.app.Activity a, String name) throws Exception {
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
        System.out.println("NUMSHOT " + name);
    }

    @Test
    public void searchBySecondNumber() throws Exception {
        SearchActivity a = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        EditText et = a.findViewById(com.elaraby.hadith.R.id.search_input);
        et.setText("6591");
        ShadowLooper.idleMainLooper(900, java.util.concurrent.TimeUnit.MILLISECONDS);
        Thread.sleep(1200);
        ShadowLooper.idleMainLooper();
        render(a, "NUMBER-6591-light");
    }
}
