package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.elaraby.hadith.AdhkarActivity;
import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The adhkar screens at a real phone size (1080 x 2340, the A36's panel), exactly as the app
 * lays them out: no forced bold, no font scaling. Light and dark.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
public class AdhkarShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1080, H = 2340;

    private ScrollView findScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private void render(Activity a, String name, int scrollY) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        ScrollView sv = findScroll(root);
        if (sv != null && scrollY >= 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, scrollY == Integer.MAX_VALUE ? max : Math.min(scrollY, max));
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
        }
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("ADHKAR shot " + name + " scroll=" + scrollY);
    }

    @Test
    public void go() throws Exception {
        String[] modes = {ThemeManager.LIGHT, ThemeManager.DARK};
        String[] tags = {"L", "D"};
        for (int m = 0; m < modes.length; m++) {
            String mode = modes[m], tag = tags[m];
            render(launch(AdhkarActivity.class, null, mode), "ADHKAR-" + tag + "-cats-top", -1);
            render(launch(AdhkarActivity.class, null, mode), "ADHKAR-" + tag + "-cats-mid", 900);
            render(launch(AdhkarActivity.class, null, mode), "ADHKAR-" + tag + "-cats-list", 2100);
            render(launch(AdhkarActivity.class, null, mode), "ADHKAR-" + tag + "-cats-foot", Integer.MAX_VALUE);

            Intent ch = new Intent(RuntimeEnvironment.getApplication(), AdhkarChapterActivity.class);
            ch.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
            ch.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
            ch.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 24);
            render(launch(AdhkarChapterActivity.class, ch, mode), "ADHKAR-" + tag + "-dhikr", -1);

            // a record the book gives a count for, with three taps made: the ring's number must draw
            com.elaraby.hadith.data.Adhkar.load(RuntimeEnvironment.getApplication());
            com.elaraby.hadith.data.Adhkar.Dhikr d77 =
                    com.elaraby.hadith.data.Adhkar.byId("dhikr-077");
            for (int t = 0; t < 3; t++) {
                com.elaraby.hadith.data.Adhkar.Progress.tap(
                        RuntimeEnvironment.getApplication(), d77);
            }
            Intent ch2 = new Intent(RuntimeEnvironment.getApplication(), AdhkarChapterActivity.class);
            ch2.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 25);
            ch2.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 3);
            render(launch(AdhkarChapterActivity.class, ch2, mode), "ADHKAR-" + tag + "-dhikr2", -1);

            // a record whose target is one, after the single tap that completes it: the check shows
            com.elaraby.hadith.data.Adhkar.Dhikr d94 =
                    com.elaraby.hadith.data.Adhkar.byId("dhikr-094");
            int idx94 = 0;
            for (int i = 0; i < com.elaraby.hadith.data.Adhkar.chapter(27).items.size(); i++) {
                if (com.elaraby.hadith.data.Adhkar.chapter(27).items.get(i).id.equals("dhikr-094")) idx94 = i;
            }
            com.elaraby.hadith.data.Adhkar.Progress.tap(
                    RuntimeEnvironment.getApplication(), d94);
            Intent ch3 = new Intent(RuntimeEnvironment.getApplication(), AdhkarChapterActivity.class);
            ch3.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
            ch3.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
            ch3.putExtra(AdhkarChapterActivity.EXTRA_INDEX, idx94);
            render(launch(AdhkarChapterActivity.class, ch3, mode), "ADHKAR-" + tag + "-dhikr3", -1);
        }
    }
}
