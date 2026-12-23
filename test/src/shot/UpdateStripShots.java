package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.net.Updater;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** The home screen with the update strip showing, in both themes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class UpdateStripShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        for (String theme : new String[]{ThemeManager.LIGHT, ThemeManager.DARK}) {
            MainActivity a = launch(MainActivity.class, null, theme);
            for (int k = 0; k < 5; k++) {
                ShadowLooper.idleMainLooper();
                Thread.sleep(250);
            }
            Updater.Info info = new Updater.Info();
            info.versionCode = 99;
            info.versionName = "0.7.3";
            a.showUpdateStrip(info);
            ShadowLooper.idleMainLooper();
            shoot(a, ThemeManager.LIGHT.equals(theme) ? "UPD-strip-light" : "UPD-strip-dark");
        }
    }

    private void shoot(MainActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        Bitmap bmp = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("strip shot " + name);
    }
}
