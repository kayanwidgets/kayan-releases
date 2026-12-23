package shot;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.SettingsActivity;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;

/** Two pieces of evidence: the «جرّب الإشعار» button in place, and a hadith whose sharh is absent. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NotifyShots {
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1105, H = 2455;

    private void boldAll(View v) {
        if (v instanceof TextView) ((TextView) v).setTypeface(((TextView) v).getTypeface(), Typeface.BOLD);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private ScrollView findScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView s = findScroll(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    private View findByText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = findByText(g.getChildAt(i), text);
                if (f != null) return f;
            }
        }
        return null;
    }

    private void write(Activity a, String name, int scrollToText) throws Exception {
        View root = a.getWindow().getDecorView();
        boldAll(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        ScrollView sv = findScroll(root);
        if (sv != null && scrollToText >= 0) {
            String label = a.getString(scrollToText);
            View target = findByText(root, label);
            int y = 0;
            if (target != null) {
                int[] pos = new int[2];
                target.getLocationInWindow(pos);
                y = Math.max(0, pos[1] - 260);
            }
            sv.scrollTo(0, y);
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
        }
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("WROTE " + name);
    }

    private <T extends Activity> T launch(Class<T> cls, Intent intent, String mode) {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
        org.robolectric.android.controller.ActivityController<T> ctrl = intent == null
                ? Robolectric.buildActivity(cls)
                : Robolectric.buildActivity(cls, intent);
        ctrl.setup();
        T a = ctrl.get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    @Test public void go() throws Exception {
        SettingsActivity s = launch(SettingsActivity.class, null, ThemeManager.LIGHT);
        write(s, "notif-settings-L", com.elaraby.hadith.R.string.reminders_section);

        SettingsActivity sd = launch(SettingsActivity.class, null, ThemeManager.DARK);
        write(sd, "notif-settings-D", com.elaraby.hadith.R.string.reminders_section);

        Intent i = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:29");
        HadithDetailActivity d = launch(HadithDetailActivity.class, i, ThemeManager.LIGHT);
        write(d, "sharh-absent-L", -1);
    }
}
