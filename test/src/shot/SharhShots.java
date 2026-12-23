package shot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.data.HadithExtras;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** The three commentary states, rendered from the shipped database. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SharhShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void states() throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        Context app = RuntimeEnvironment.getApplication();
        java.io.File dbf = app.getDatabasePath("hadith.db");
        if (dbf.exists()) dbf.delete();
        new java.io.File(dbf.getPath() + ".stamp").delete();
        try { com.elaraby.hadith.data.ContentDb.ensureInstalled(app); } catch (Exception e) { System.out.println("install failed " + e); }
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        String[] ids = {"muslim:16.3", "muslim:130", "muslim:1", "muslim:u8"};
        for (String id : ids) {
            HadithExtras.Sharh s = HadithExtras.sharh(app, id);
            System.out.println("SHARH " + id + " kind=" + (s == null ? "null" : s.kind)
                    + " ref=" + (s == null ? "-" : s.sourceRef)
                    + " len=" + (s == null || s.text == null ? 0 : s.text.length())
                    + " reason=" + (s == null ? "" : s.reason));
            Intent d = new Intent(app, HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, id);
            ActivityController<HadithDetailActivity> c =
                    Robolectric.buildActivity(HadithDetailActivity.class, d).setup();
            Activity a = c.get();
            ShadowLooper.idleMainLooper();
            View root = a.getWindow().getDecorView();
            android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int W = dm.widthPixels, H = dm.heightPixels;
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
            ScrollView sv = find(root);
            if (sv != null && sv.getChildAt(0) != null) {
                int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
                int target = max;
                if (id.equals("muslim:16.3")) {
                    View t = findByText(sv, "الشرح");
                    if (t != null) {
                        int y = 0;
                        View v = t;
                        while (v != null && v != sv) { y += v.getTop(); v = (View) v.getParent(); }
                        target = Math.max(0, Math.min(max, y - 60));
                    }
                }
                sv.scrollTo(0, target);
                root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, W, H);
            }
            Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            File f = new File(OUT, "sharh-" + id.replace(':', '-') + ".png");
            FileOutputStream o = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
        }
    }

    private View findByText(View v, String text) {
        if (v instanceof android.widget.TextView) {
            CharSequence cs = ((android.widget.TextView) v).getText();
            if (cs != null && cs.toString().trim().equals(text)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findByText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private ScrollView find(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }
}
