package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** the new topics entry points: search bar pill and the home card */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TopicsEntryShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void save(View v, String name) throws Exception {
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2340;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File f = new File(OUT, name + ".png");
        f.getParentFile().mkdirs();
        FileOutputStream o = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    private void search(boolean dark, String name) throws Exception {
        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), dark ? ThemeManager.DARK : ThemeManager.LIGHT);
        SearchActivity a = Robolectric.buildActivity(SearchActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        save(root, name);
    }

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

    private void home(boolean dark, String name) throws Exception {
        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), dark ? ThemeManager.DARK : ThemeManager.LIGHT);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        ScrollView sv = findScroll(root);
        if (sv == null) { save(root, name); return; }
        View body = sv.getChildAt(0);
        int h = Math.max(body.getHeight(), sv.getHeight());
        body.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        h = body.getMeasuredHeight();
        body.layout(0, 0, 1080, h);
        Bitmap bmp = Bitmap.createBitmap(1080, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(com.elaraby.hadith.ui.Ui.color(a, com.elaraby.hadith.R.color.bg));
        body.draw(c);
        File f = new File(OUT, name + ".png");
        FileOutputStream o = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void searchLight() throws Exception { search(false, "T-search-light"); }
    @Test public void searchDark() throws Exception { search(true, "T-search-dark"); }
    @Test public void homeLight() throws Exception { home(false, "T-home-light"); }
    @Test public void homeDark() throws Exception { home(true, "T-home-dark"); }
}
