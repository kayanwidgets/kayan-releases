package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.TasbihActivity;
import com.elaraby.hadith.tasbih.PanelView;
import com.elaraby.hadith.tasbih.TasbihStore;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** Which way does each progress bar fill? 10% and 90%, light and dark, panel and page. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PanelBarShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private static void save(Bitmap b, String name) throws Exception {
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    /** Prints the mean brightness of the left and right thirds of a horizontal strip. */
    private static String sides(Bitmap b, int y0, int y1) {
        int w = b.getWidth();
        double l = 0, r = 0;
        int n = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = (int) (w * 0.10); x < (int) (w * 0.30); x++) {
                int p = b.getPixel(x, y);
                l += ((p >> 16) & 255) + ((p >> 8) & 255) + (p & 255);
                n++;
            }
        }
        int m = n;
        for (int y = y0; y < y1; y++) {
            for (int x = (int) (w * 0.70); x < (int) (w * 0.90); x++) {
                int p = b.getPixel(x, y);
                r += ((p >> 16) & 255) + ((p >> 8) & 255) + (p & 255);
            }
        }
        return String.format("left=%.0f right=%.0f", l / m, r / m);
    }

    @Test
    public void panelAndPage() throws Exception {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        float d = ctx.getResources().getDisplayMetrics().density;
        int w = Math.round(260 * d), h = Math.round(300 * d);

        for (boolean night : new boolean[]{false, true}) {
            for (int pct : new int[]{10, 90}) {
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                Bitmap wall = BitmapFactory.decodeFile(night ? "/downloads/busy-dark.png" : "/downloads/busy-light.png");
                c.drawBitmap(wall, null, new android.graphics.Rect(0, 0, w, h), null);
                PanelView v = new PanelView(ctx);
                v.setNight(night);
                v.setState("سبحان الله وبحمده", "٣٣", "من ١٠٠", pct, false);
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, w, h);
                v.draw(c);
                String name = "bar-panel-" + pct + (night ? "-D" : "-L");
                save(bmp, name);
                int y0 = (int) (h * 0.80), y1 = (int) (h * 0.84);
                System.out.println("DIAG " + name + " " + sides(bmp, y0, y1));
            }
        }

        // the page's own bar, same two values
        TasbihStore store = new TasbihStore(ctx);
        for (boolean night : new boolean[]{false, true}) {
            for (int pct : new int[]{10, 90}) {
                store.setTarget(100);
                store.setCount(pct);
                ThemeManager.setMode(ctx, night ? ThemeManager.DARK : ThemeManager.LIGHT);
                ActivityController<TasbihActivity> ctl =
                        Robolectric.buildActivity(TasbihActivity.class, new Intent(ctx, TasbihActivity.class)).setup();
                TasbihActivity a = ctl.get();
                ShadowLooper.idleMainLooper();
                View root = a.getWindow().getDecorView();
                android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
                int W = dm.widthPixels, H = dm.heightPixels;
                root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, W, H);
                Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(b));
                String name = "bar-page-" + pct + (night ? "-D" : "-L");
                save(b, name);
                System.out.println("DIAG " + name + " " + W + "x" + H);
                ctl.pause().stop().destroy();
            }
        }
    }
}
