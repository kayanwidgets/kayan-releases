package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.data.HadithRepository;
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

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-ldrtl-xxhdpi")
public class FavDetailShot {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void favourited() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        HadithRepository repo = HadithRepository.get(app);
        repo.setFavourite("bukhari:1", "bukhari", true);
        for (String mode : new String[]{ThemeManager.LIGHT, ThemeManager.DARK}) {
            ThemeManager.setMode(app, mode);
            Intent d = new Intent(app, HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:1");
            ActivityController<HadithDetailActivity> c =
                    Robolectric.buildActivity(HadithDetailActivity.class, d).setup();
            HadithDetailActivity a = c.get();
            ShadowLooper.idleMainLooper();
            View root = a.getWindow().getDecorView();
            android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int W = dm.widthPixels, H = dm.heightPixels;
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
            Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            String name = "fav-detail-" + (ThemeManager.DARK.equals(mode) ? "D" : "L");
            FileOutputStream o = new FileOutputStream(new File(OUT, name + ".png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("WROTE " + name);
            c.pause().stop().destroy();
        }
    }
}
