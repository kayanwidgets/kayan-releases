package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** The whole home page, top to bottom, as one tall image. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FullHomeShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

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

    private void shoot(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int W = a.getResources().getDisplayMetrics().widthPixels;
        int H = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);

        ScrollView sv = findScroll(decor);
        if (sv == null) throw new IllegalStateException("no scroll view");
        View page = sv.getChildAt(0);
        page.setBackgroundColor(com.elaraby.hadith.ui.Ui.color(a, com.elaraby.hadith.R.color.bg));
        page.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int ph = page.getMeasuredHeight();
        page.layout(0, 0, W, ph);
        System.out.println("DIAG page height " + ph + " at width " + W);

        Bitmap bmp = Bitmap.createBitmap(W, ph, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(com.elaraby.hadith.ui.Ui.color(a, com.elaraby.hadith.R.color.bg));
        page.draw(c);
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " " + W + "x" + ph);
    }

    private void run(String mode, String name) throws Exception {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class);
        c.setup();
        ShadowLooper.idleMainLooper();
        shoot(c.get(), name);
    }

    @Test
    public void fullHome() throws Exception {
        run(ThemeManager.LIGHT, "F-home-full-light");
        run(ThemeManager.DARK, "F-home-full-dark");
    }
}
