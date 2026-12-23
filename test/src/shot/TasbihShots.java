package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.TasbihActivity;
import com.elaraby.hadith.tasbih.TasbihStore;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** The tasbih page at 1, 40 and 10000, light and dark: ring, block, header. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TasbihShots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2340);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final boolean BOLD = Boolean.getBoolean("shot.bold");

    private void boldAll(View v) {
        if (v instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) v;
            t.setTypeface(android.graphics.Typeface.create(t.getTypeface(), android.graphics.Typeface.BOLD));
            t.setTextScaleX(1.08f);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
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

    @Test
    public void tasbih() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        int[] counts = {0, 1, 40, 10000};
        String[] modes = {ThemeManager.LIGHT, ThemeManager.DARK};
        for (String mode : modes) {
            for (int c : counts) {
                ThemeManager.setMode(app, mode);
                TasbihStore store = new TasbihStore(app);
                store.setTarget(33);
                store.setCount(c);
                ActivityController<TasbihActivity> ctrl = Robolectric.buildActivity(TasbihActivity.class);
                ctrl.setup();
                ShadowLooper.idleMainLooper();
                shot(ctrl.get(), "9a-tasbih-" + c + "-" + (ThemeManager.DARK.equals(mode) ? "dark" : "light")
                        + (BOLD ? "-bold" : ""));
                ctrl.pause().stop().destroy();
            }
        }
    }
}
