package shot;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.WirdActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Where does the wird heading land on a 320dp phone at 130% bold? */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h568dp-xhdpi")
public class WirdHeadCheck extends ReviewShots {

    private void walk(View v, int depth) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            CharSequence s = t.getText();
            if (s != null && (s.toString().contains("أحاديث الورد") || s.toString().contains("تتغير"))) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                System.out.println("HEAD text=" + s + " vis=" + v.getVisibility()
                        + " w=" + v.getWidth() + " h=" + v.getHeight()
                        + " x=" + loc[0] + " y=" + loc[1]
                        + " root=" + v.getRootView().getWidth());
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), depth + 1);
        }
    }

    @Test public void go() throws Exception {
        android.content.Context app = ApplicationProvider.getApplicationContext();
        com.elaraby.hadith.ui.ThemeManager.setMode(app, com.elaraby.hadith.ui.ThemeManager.LIGHT);
        WirdActivity a = launch(WirdActivity.class, null, com.elaraby.hadith.ui.ThemeManager.LIGHT);
        View root = a.getWindow().getDecorView();
        android.util.DisplayMetrics dm = app.getResources().getDisplayMetrics();
        root.measure(View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dm.heightPixels, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, dm.widthPixels, dm.heightPixels);
        walk(root, 0);
        System.out.println("HEAD done");
    }
}
