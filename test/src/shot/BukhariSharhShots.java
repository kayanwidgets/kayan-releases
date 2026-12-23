package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.HadithDetailActivity;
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

/** The three Bukhari commentary states, on a test database that carries a small table. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class BukhariSharhShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void shot(String id, String name) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        File installed = app.getDatabasePath("hadith.db");
        new File(installed.getPath() + ".stamp").delete();
        installed.delete();
        Intent d = new Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, id);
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
        android.view.View sc = findScroll(root);
        if (sc instanceof android.view.ViewGroup && ((android.view.ViewGroup) sc).getChildCount() > 0) {
            View child = ((android.view.ViewGroup) sc).getChildAt(0);
            int ch = Math.max(child.getHeight(), child.getMeasuredHeight());
            if (ch > 0) {
                Bitmap tall = Bitmap.createBitmap(W, ch, Bitmap.Config.ARGB_8888);
                child.draw(new Canvas(tall));
                FileOutputStream to = new FileOutputStream(new File(OUT, "bsharhfull-" + name + ".png"));
                tall.compress(Bitmap.CompressFormat.PNG, 100, to);
                to.close();
                System.out.println("DIAG tall bsharh-" + name + " h=" + ch);
            }
        }
        FileOutputStream o = new FileOutputStream(new File(OUT, "bsharh-" + name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("DIAG wrote bsharh-" + name);
        c.pause().stop().destroy();
    }

    private static android.view.View findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test
    public void states() throws Exception {
        shot("bukhari:1", "own");
        shot("bukhari:2", "none");
        shot("bukhari:3", "absent");
    }
}
