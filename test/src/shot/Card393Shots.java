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

/** The dhikr card and the sort screen at 393 wide (Galaxy A36), light and dark. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class Card393Shots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1179, H = 2553;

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
        System.out.println("C393 shot " + name);
    }

    private Intent card(int index) {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, index);
        return i;
    }

    @Test
    public void go() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        shot(launch(AdhkarChapterActivity.class, card(0), "light"), "C393-light-open");
        shot(launch(AdhkarChapterActivity.class, card(0), "dark"), "C393-dark-open");

        Intent s = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarSortActivity.class);
        s.putExtra(AdhkarSortActivity.EXTRA_FILTER, "morning");
        shot(launch(AdhkarSortActivity.class, s, "light"), "S393-light");
        shot(launch(AdhkarSortActivity.class, s, "dark"), "S393-dark");
    }
}
