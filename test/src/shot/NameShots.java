package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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
import com.elaraby.hadith.SplashActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** The app name as it really renders: home header and splash, both themes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NameShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void save(Activity a, String name, int cropH) throws Exception {
        View decor = a.getWindow().getDecorView();
        int W = a.getResources().getDisplayMetrics().widthPixels;
        int H = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);
        Bitmap full = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(full);
        c.drawColor(com.elaraby.hadith.ui.Ui.color(a, com.elaraby.hadith.R.color.bg));
        decor.draw(c);
        int h = Math.min(cropH, H);
        Bitmap bmp = Bitmap.createBitmap(full, 0, 0, W, h);
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " " + W + "x" + h);
    }

    @Test
    public void homeHeader() throws Exception {
        for (String mode : new String[]{ThemeManager.LIGHT, ThemeManager.DARK}) {
            ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
            ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class);
            c.setup();
            ShadowLooper.idleMainLooper();
            save(c.get(), "N-home-" + mode, 900);
        }
    }

    @Test
    public void splash() throws Exception {
        for (String mode : new String[]{ThemeManager.LIGHT, ThemeManager.DARK}) {
            ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
            ActivityController<SplashActivity> c = Robolectric.buildActivity(SplashActivity.class);
            c.setup();
            ShadowLooper.idleMainLooper();
            save(c.get(), "N-splash-" + mode, 2340);
        }
    }
}
