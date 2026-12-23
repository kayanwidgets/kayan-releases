package shot;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.elaraby.hadith.TasbihActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class TypeDiag {

    private void dump(View v, List<String> out) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            CharSequence cs = t.getText();
            if (cs != null && cs.length() > 0 && cs.length() < 30)
                out.add("size=" + Math.round(t.getTextSize()) + " len=" + cs.length());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) dump(g.getChildAt(i), out);
        }
    }

    @Test
    public void go() throws Exception {
        float s = Float.parseFloat(System.getProperty("scale", "1.0"));
        android.content.Context app = RuntimeEnvironment.getApplication();
        Configuration cfg = new Configuration(app.getResources().getConfiguration());
        cfg.fontScale = s;
        app.getResources().updateConfiguration(cfg, app.getResources().getDisplayMetrics());
        Activity a = Robolectric.buildActivity(TasbihActivity.class).setup().get();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        List<String> out = new ArrayList<>();
        dump(a.getWindow().getDecorView(), out);
        System.out.println("DIAG scale=" + s + " cfg=" + a.getResources().getConfiguration().fontScale
                + " density=" + a.getResources().getDisplayMetrics().density
                + " scaledDensity=" + a.getResources().getDisplayMetrics().scaledDensity);
        for (String x : out) System.out.println("DIAG   " + x);
    }
}
