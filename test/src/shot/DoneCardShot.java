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

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** «تم بفضل الله» when the last record in the list is finished. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class DoneCardShot extends ReviewShots {

    private void boldAll(View v) {
        if (v instanceof TextView) ((TextView) v).setTypeface(Typeface.create(((TextView) v).getTypeface(), Typeface.BOLD));
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private void write(Activity a, String name) throws Exception {
        DisplayMetrics dm = ApplicationProvider.getApplicationContext().getResources().getDisplayMetrics();
        View root = a.getWindow().getDecorView();
        boldAll(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, dm.widthPixels, dm.heightPixels);
        Bitmap bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DONE " + name);
    }

    private View find(View v) {
        if (v instanceof com.elaraby.hadith.ui.BeadRing) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void go() throws Exception {
        android.content.Context app = ApplicationProvider.getApplicationContext();
        Adhkar.load(app);
        com.elaraby.hadith.ui.ThemeManager.setMode(app, com.elaraby.hadith.ui.ThemeManager.LIGHT);
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> all = ch.items(null);
        // everything finished except the first record, which the tap below finishes
        for (int i = 1; i < all.size(); i++) {
            Adhkar.Dhikr d = all.get(i);
            if (d.isInstruction()) continue;
            for (int t = 0; t < 200 && !Adhkar.Progress.done(app, d); t++) Adhkar.Progress.tap(app, d);
        }
        Intent i = new Intent(app, AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 0);
        AdhkarChapterActivity a = launch(AdhkarChapterActivity.class, i, com.elaraby.hadith.ui.ThemeManager.LIGHT);
        Adhkar.Dhikr first = all.get(0);
        for (int t = 0; t < 200 && !Adhkar.Progress.done(app, first); t++) Adhkar.Progress.tap(app, first);
        write(a, "done-before-tap");
        View ring = find(a.getWindow().getDecorView());
        System.out.println("DONE ring=" + (ring != null));
        if (ring != null) {
            ring.performClick();
            View root = a.getWindow().getDecorView();
            android.util.DisplayMetrics dm = app.getResources().getDisplayMetrics();
            root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, dm.widthPixels, dm.heightPixels);
            write(a, "done-card");
        }
        System.out.println("DONE allDone=" + Adhkar.Progress.done(app, first));
    }
}
