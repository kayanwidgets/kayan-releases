package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** The home screen: what the tiles really show, and what their subtitles measure. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomeShots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2340);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private static final boolean BOLD = Boolean.getBoolean("shot.bold");

    private void boldAll(View v) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            t.setTypeface(android.graphics.Typeface.create(t.getTypeface(), android.graphics.Typeface.BOLD));
            t.setTextScaleX(1.08f);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        if (BOLD) {
            boldAll(root);
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
        }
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
        System.out.println("DIAG wrote " + name);
    }

    private android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private void walk(View v, int depth) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            CharSequence cs = t.getText();
            String s = cs == null ? "" : cs.toString();
            if (s.length() < 40) {
                System.out.println("DIAG tv h=" + t.getHeight() + " w=" + t.getWidth()
                        + " text=" + s);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), depth + 1);
        }
    }

    private void fontScale(float scale) {
        android.content.res.Resources r = org.robolectric.RuntimeEnvironment.getApplication().getResources();
        android.util.DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
        System.out.println("DIAG fontScale=" + r.getConfiguration().fontScale);
    }

    @Test
    public void homeLight() throws Exception {
        fontScale(1.0f);
        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class);
        c.setup();
        ShadowLooper.idleMainLooper();
        shot(c.get(), "98-home-light");
        android.widget.ScrollView sv = findScroll(c.get().getWindow().getDecorView());
        if (sv != null && sv.getChildCount() > 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, max);
            System.out.println("DIAG scrolled to=" + max + " page=" + sv.getChildAt(0).getHeight());
            shot(c.get(), "98-home-light-bottom");
        }
    }

    @Test
    public void home() throws Exception {
        float fs = Float.parseFloat(System.getProperty("shot.fs", "1.0"));
        boolean bold = Boolean.parseBoolean(System.getProperty("shot.bold", "false"));
        fontScale(fs);

        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), ThemeManager.DARK);
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class);
        c.setup();
        ShadowLooper.idleMainLooper();
        String tag = "99-home-dark-" + (int) (fs * 100) + (bold ? "-bold" : "");
        shot(c.get(), tag);
        walk(c.get().getWindow().getDecorView(), 0);
        // and the foot of the page, where the library tiles live
        android.widget.ScrollView sv = findScroll(c.get().getWindow().getDecorView());
        if (sv != null && sv.getChildCount() > 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, max);
            System.out.println("DIAG scrolled to=" + max + " page=" + sv.getChildAt(0).getHeight());
            shot(c.get(), tag + "-bottom");
        }
    }
}
