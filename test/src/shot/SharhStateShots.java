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

/** The same Muslim hadith twice: one the edition explains, one it does not. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class SharhStateShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final String TAG = System.getProperty("sharh.tag", "main");

    private void shot(String id, String name) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        // drop the installed copy so the run really reads the asset on disk: the copy is
        // keyed by content version and would otherwise survive an asset swap
        File installed = app.getDatabasePath("hadith.db");
        try {
            android.database.sqlite.SQLiteDatabase d0 = android.database.sqlite.SQLiteDatabase
                    .openDatabase(installed.getPath(), null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
            android.database.Cursor q = d0.rawQuery("SELECT count(*) FROM sqlite_master WHERE name='sharh_muslim'", null);
            q.moveToNext();
            System.out.println("DIAG before-delete installed=" + installed + " hasTable=" + q.getInt(0));
            q.close(); d0.close();
        } catch (Exception e) {
            System.out.println("DIAG before-delete no installed db: " + e);
        }
        new File(installed.getPath() + ".stamp").delete();
        installed.delete();
        System.out.println("DIAG after-delete exists=" + installed.exists());
        try {
            java.io.InputStream in = app.getAssets().open("hadith.db");
            System.out.println("DIAG asset available=" + in.available());
            in.close();
        } catch (Exception e) {
            System.out.println("DIAG asset error " + e);
        }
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
        // the commentary sits below the fold: draw the scrolling content at full length too
        android.view.View sc = findScroll(root);
        if (sc instanceof android.view.ViewGroup
                && ((android.view.ViewGroup) sc).getChildCount() > 0) {
            View child = ((android.view.ViewGroup) sc).getChildAt(0);
            int ch = Math.max(child.getHeight(), child.getMeasuredHeight());
            if (ch > 0) {
                Bitmap tall = Bitmap.createBitmap(W, ch, Bitmap.Config.ARGB_8888);
                Canvas tc = new Canvas(tall);
                tc.translate(0, 0);
                child.draw(tc);
                FileOutputStream to = new FileOutputStream(
                        new File(OUT, "sharhfull-" + TAG + "-" + name + ".png"));
                tall.compress(Bitmap.CompressFormat.PNG, 100, to);
                to.close();
                System.out.println("DIAG tall " + TAG + "-" + name + " h=" + ch);
            }
        }
        FileOutputStream o = new FileOutputStream(new File(OUT, "sharhstate-" + TAG + "-" + name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("DIAG wrote sharhstate-" + TAG + "-" + name);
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
        shot("muslim:7", "own");
        shot("muslim:u8", "none");
    }
}
