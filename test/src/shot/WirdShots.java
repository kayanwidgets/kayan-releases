package shot;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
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

import com.elaraby.hadith.WirdActivity;
import com.elaraby.hadith.daily.Wird;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.List;

/** The daily portion screen: fresh day, part-read day, dark, and bold at 1.3. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WirdShots {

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

    private SharedPreferences prefs() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("wird", Context.MODE_PRIVATE);
    }

    private void state(int read, int streak, int best) {
        SharedPreferences p = prefs();
        p.edit().clear().commit();
        String today = LocalDate.now().toString();
        List<String> ids = Wird.idsFor(RuntimeEnvironment.getApplication(), today);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < read && i < ids.size(); i++) {
            if (sb.length() > 0) sb.append(',');
            sb.append(ids.get(i));
        }
        SharedPreferences.Editor e = p.edit().putString("read." + today, sb.toString());
        if (streak > 0) {
            e.putInt("streak", streak).putInt("best", best)
                    .putString("last_done", LocalDate.now().minusDays(1).toString());
        }
        e.commit();
        System.out.println("DIAG ids=" + ids + " read=" + sb);
    }

    private WirdActivity open() {
        ActivityController<WirdActivity> c = Robolectric.buildActivity(WirdActivity.class);
        c.setup();
        ShadowLooper.idleMainLooper();
        return c.get();
    }

    @Test
    public void wird() throws Exception {
        fontScale(1.0f);
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
        state(0, 0, 0);
        shot(open(), "wird-light-fresh");

        state(3, 7, 14);
        WirdActivity a = open();
        shot(a, "wird-light-3of5");

        fontScale(1.3f);
        WirdActivity b = open();
        boldAll(b.getWindow().getDecorView());
        shot(b, "wird-light-3of5-bold130");
        // and the same size without forcing bold: the app's own 130% text
        shot(open(), "wird-light-3of5-fs130");
        fontScale(1.0f);

        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.DARK);
        shot(open(), "wird-dark-3of5");

        state(5, 8, 14);
        shot(open(), "wird-dark-done");
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
    }
}
