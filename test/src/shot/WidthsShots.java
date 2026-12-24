package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.AdhkarSortActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The sort screen at 360 and 320, and the dhikr card at 320. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h780dp-xxhdpi")
public class WidthsShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void shot(Activity a, String name, int w, int h) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("W shot " + name);
    }

    private Intent card() {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 0);
        return i;
    }

    private Intent sort() {
        Intent s = new Intent(ApplicationProvider.getApplicationContext(), AdhkarSortActivity.class);
        s.putExtra(AdhkarSortActivity.EXTRA_FILTER, "morning");
        return s;
    }

    @Test
    public void at360() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        shot(launch(AdhkarSortActivity.class, sort(), "light"), "S360-light", 1080, 2340);
    }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h568dp-xhdpi")
    public void at320() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        shot(launch(AdhkarSortActivity.class, sort(), "light"), "S320-light", 640, 1136);
        shot(launch(AdhkarChapterActivity.class, card(), "light"), "C320-light", 640, 1136);
    }
}
