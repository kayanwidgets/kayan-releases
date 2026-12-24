package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.util.DisplayMetrics;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarActivity;
import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.AdhkarSortActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/** The library, the dhikr card and the sort screen at 412dp, light and dark. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h915dp-xxhdpi")
public class W412Shots extends ReviewShots {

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
        System.out.println("W412 " + name + " px=" + w + "x" + h);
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
    public void all() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        render(launch(AdhkarActivity.class, null, "light"), "L412-light");
        render(launch(AdhkarActivity.class, null, "dark"), "L412-dark");
        render(launch(AdhkarChapterActivity.class, card(), "light"), "C412-light");
        render(launch(AdhkarChapterActivity.class, card(), "dark"), "C412-dark");
        render(launch(AdhkarSortActivity.class, sort(), "light"), "S412-light");
        render(launch(AdhkarSortActivity.class, sort(), "dark"), "S412-dark");
    }
}
