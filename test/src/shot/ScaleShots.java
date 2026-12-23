package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.SettingsActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.FileOutputStream;

/** Font-scale / width checks for the screens the tasbih fix did not touch. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScaleShots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2340);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void fontScale(android.content.Context app, float scale) {
        android.content.res.Resources r = app.getResources();
        android.util.DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
    }

    private <T extends Activity> T launch(Class<T> cls, Intent intent, String mode) {
        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), mode);
        ActivityController<T> ctrl = intent == null
                ? Robolectric.buildActivity(cls)
                : Robolectric.buildActivity(cls, intent);
        ctrl.setup();
        T a = ctrl.get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private void search(SearchActivity a, String q) {
        android.widget.EditText et = a.findViewById(com.elaraby.hadith.R.id.search_input);
        et.setText(q);
        ShadowLooper.idleMainLooper(800, java.util.concurrent.TimeUnit.MILLISECONDS);
        try { Thread.sleep(900); } catch (InterruptedException ignored) { }
        ShadowLooper.idleMainLooper();
    }

    private static final boolean BOLD = Boolean.getBoolean("shot.bold");

    /** Samsung's «خط عريض» widens every glyph; emulate it on every TextView before measuring. */
    private void boldAll(View v) {
        if (v instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) v;
            t.setTypeface(android.graphics.Typeface.create(t.getTypeface(),
                    android.graphics.Typeface.BOLD));
            t.setTextScaleX(1.08f);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        if (BOLD) { boldAll(root); root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H); }
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name);
    }

    @Test
    public void scaleScreens() throws Exception {
        String q = System.getProperty("shot.qualifiers");
        if (q != null && !q.isEmpty()) org.robolectric.RuntimeEnvironment.setQualifiers(q);
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        String tag = System.getProperty("shot.tag", "393");

        float[] scales = new float[]{1.0f, 1.3f, 2.0f};
        for (float sc : scales) {
            fontScale(app, sc);
            String s = String.valueOf(sc);

            Intent d = new Intent(app, HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:3902");
            shot(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "80-" + tag + (BOLD ? "-bold" : "") + "-s" + s + "-detail-light");

            Intent d1 = new Intent(app, HadithDetailActivity.class);
            d1.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:1");
            shot(launch(HadithDetailActivity.class, d1, ThemeManager.DARK), "81-" + tag + (BOLD ? "-bold" : "") + "-s" + s + "-detail-dark");

            SearchActivity r = launch(SearchActivity.class, null, ThemeManager.LIGHT);
            search(r, "الرحمة");
            shot(r, "82-" + tag + (BOLD ? "-bold" : "") + "-s" + s + "-results-light");

            com.elaraby.hadith.tasbih.TasbihStore ts = new com.elaraby.hadith.tasbih.TasbihStore(app);
            ts.setTarget(33); ts.setCount(11);
            shot(launch(com.elaraby.hadith.TasbihActivity.class, null, ThemeManager.LIGHT),
                    "85-" + tag + (BOLD ? "-bold" : "") + "-s" + s + "-tasbih-light");

            shot(launch(SettingsActivity.class, null, ThemeManager.LIGHT), "83-" + tag + "-s" + s + "-settings-light");
            shot(launch(com.elaraby.hadith.DhikrPickerActivity.class, null, ThemeManager.LIGHT),
                    "84-" + tag + (BOLD ? "-bold" : "") + "-s" + s + "-dhikr-light");
        }
        fontScale(app, 1.0f);
    }
}
