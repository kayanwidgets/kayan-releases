package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The dhikr card exactly as it opens, at 360 wide, light and dark, and once with the counter part-way. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h780dp-xxhdpi")
public class Card360Shots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1080, H = 2340;

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("CARD shot " + name);
    }

    private Intent card() {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 0);
        return i;
    }

    @Test
    public void go() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        shot(launch(AdhkarChapterActivity.class, card(), "light"), "CARD360-light-open");
        shot(launch(AdhkarChapterActivity.class, card(), "dark"), "CARD360-dark-open");

        // the ring part-way: two taps on a card whose count is three
        Adhkar.Dhikr d = Adhkar.byId("dhikr-078");
        if (d != null) {
            Adhkar.Progress.tap(ApplicationProvider.getApplicationContext(), d);
            Adhkar.Progress.tap(ApplicationProvider.getApplicationContext(), d);
        }
        Intent mid = card();
        mid.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 1);
        shot(launch(AdhkarChapterActivity.class, mid, "light"), "CARD360-light-count");
        shot(launch(AdhkarChapterActivity.class, mid, "dark"), "CARD360-dark-count");
    }
}
