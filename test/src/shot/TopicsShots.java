package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.TopicsActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TopicsShots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2400);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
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

    private void fontScale(float scale) {
        android.content.res.Resources r = RuntimeEnvironment.getApplication().getResources();
        android.util.DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
    }

    private TopicsActivity open() {
        ActivityController<TopicsActivity> c = Robolectric.buildActivity(TopicsActivity.class);
        c.setup();
        ShadowLooper.idleMainLooper();
        return c.get();
    }

    @Test
    public void topics() throws Exception {
        fontScale(1.0f);
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
        shot(open(), "topics-light");
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.DARK);
        shot(open(), "topics-dark");
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
        fontScale(1.3f);
        TopicsActivity b = open();
        boldAll(b.getWindow().getDecorView());
        shot(b, "topics-light-bold130");
        fontScale(1.0f);
    }
}
