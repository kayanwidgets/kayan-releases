package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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

/**
 * The adhkar screens under his own font: bold text at the app's largest accepted scale, at the
 * four widths he asked for. Every screen that reserves a fixed height for text shows up here.
 */
@RunWith(RobolectricTestRunner.class)
public class FontShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void boldAll(View v) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            t.setTypeface(Typeface.create(t.getTypeface(), Typeface.BOLD));
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private void write(Activity a, String name) throws Exception {
        DisplayMetrics dm = ApplicationProvider.getApplicationContext().getResources()
                .getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        View root = a.getWindow().getDecorView();
        boldAll(root);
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
        System.out.println("FONT " + name + " " + w + "x" + h);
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

    private void all(String tag) throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        write(launch(AdhkarActivity.class, null, "light"), "F" + tag + "-lib-L");
        write(launch(AdhkarActivity.class, null, "dark"), "F" + tag + "-lib-D");
        write(launch(AdhkarChapterActivity.class, card(), "light"), "F" + tag + "-card-L");
        write(launch(AdhkarChapterActivity.class, card(), "dark"), "F" + tag + "-card-D");
        write(launch(AdhkarSortActivity.class, sort(), "light"), "F" + tag + "-sort-L");
        write(launch(AdhkarSortActivity.class, sort(), "dark"), "F" + tag + "-sort-D");
    }

    @Test @Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h568dp-xhdpi") public void w320() throws Exception { all("320"); }
    @Test @Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h740dp-xhdpi") public void w360() throws Exception { all("360"); }
    @Test @Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi") public void w393() throws Exception { all("393"); }
    @Test @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-xxhdpi") public void w412() throws Exception { all("412"); }
}
