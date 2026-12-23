package shot;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.ui.ThemeManager;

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
public class NarrDiag {

    private void collect(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence c = ((TextView) v).getText();
            if (c != null && c.length() > 2) out.add(c.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void go() throws Exception {
        for (String id : new String[]{"muslim:26.13", "muslim:26.2"}) {
            ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, id);
            Activity a = Robolectric.buildActivity(HadithDetailActivity.class, d).setup().get();
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            List<String> texts = new ArrayList<>();
            collect(a.getWindow().getDecorView(), texts);
            boolean others = false, child = false;
            int rows = 0;
            for (String t : texts) {
                if (t.contains("روايات أخرى لهذا الرقم")) others = true;
                if (t.contains("رواية أخرى للحديث نفسه")) child = true;
                if (t.startsWith("رواية رقم")) rows++;
            }
            System.out.println("DIAG " + id + " listCard=" + others + " childCard=" + child + " childRows=" + rows);
        }
    }
}
