package shot;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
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

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.TopicsActivity;
import com.elaraby.hadith.WirdActivity;
import com.elaraby.hadith.daily.Wird;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.List;

/**
 * Width matrix for the new screens: topics tiles, the wird card on home and the
 * wird screen, at 320/360/393/412 dp, light and dark, plain and bold at 130%.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SizeMatrixShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private int W = 1080, H = 2340;

    private void metrics(Activity a) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        W = dm.widthPixels;
        H = dm.heightPixels;
    }

    private void fontScale(float scale) {
        Resources r = RuntimeEnvironment.getApplication().getResources();
        DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
    }

    private void boldAll(View v) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            t.setTypeface(Typeface.create(t.getTypeface(), Typeface.BOLD));
            t.setTextScaleX(1.08f);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private void shot(Activity a, String name, boolean bold) throws Exception {
        View root = a.getWindow().getDecorView();
        if (bold) boldAll(root);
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
        System.out.println("DIAG wrote " + name + " " + W + "x" + H);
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

    private void state(int read, int streak, int best) {
        SharedPreferences p = RuntimeEnvironment.getApplication()
                .getSharedPreferences("wird", Context.MODE_PRIVATE);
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
    }

    private <T extends Activity> T launch(Class<T> cls, String mode) {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
        ActivityController<T> ctrl = Robolectric.buildActivity(cls);
        ctrl.setup();
        T a = ctrl.get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private void run(String tag, boolean bold) throws Exception {
        if (bold) fontScale(1.3f);
        state(3, 7, 14);

        TopicsActivity tl = launch(TopicsActivity.class, ThemeManager.LIGHT);
        metrics(tl);
        shot(tl, "S" + tag + (bold ? "-b" : "") + "-topics-light", bold);

        TopicsActivity td = launch(TopicsActivity.class, ThemeManager.DARK);
        shot(td, "S" + tag + (bold ? "-b" : "") + "-topics-dark", bold);

        MainActivity mh = launch(MainActivity.class, ThemeManager.LIGHT);
        android.widget.ScrollView sv = findScroll(mh.getWindow().getDecorView());
        if (sv != null && sv.getChildCount() > 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, max);
        }
        shot(mh, "S" + tag + (bold ? "-b" : "") + "-home-wird", bold);

        WirdActivity wl = launch(WirdActivity.class, ThemeManager.LIGHT);
        shot(wl, "S" + tag + (bold ? "-b" : "") + "-wird-light", bold);

        WirdActivity wd = launch(WirdActivity.class, ThemeManager.DARK);
        shot(wd, "S" + tag + (bold ? "-b" : "") + "-wird-dark", bold);
    }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h832dp-450dpi")
    public void w320() throws Exception { run("320", false); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h832dp-450dpi")
    public void w320bold() throws Exception { run("320", true); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h832dp-450dpi")
    public void w360() throws Exception { run("360", false); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h832dp-450dpi")
    public void w360bold() throws Exception { run("360", true); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
    public void w393() throws Exception { run("393", false); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
    public void w393bold() throws Exception { run("393", true); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public void w412() throws Exception { run("412", false); }

    @Test
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public void w412bold() throws Exception { run("412", true); }
}
