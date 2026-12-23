package shot;

import android.app.Activity;
import android.content.Intent;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** روايات أخرى لهذا الرقم: صفحة الأم وصفحة الرواية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class NarrationShots extends ReviewShots {

    private void open(String id, String name, int offset) throws Exception {
        Intent d = new Intent(org.robolectric.RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, id);
        write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), name, offset);
    }

    @Test
    public void go() throws Exception {
        open("muslim:26.13", "N-parent-0", 0);
        open("muslim:26.13", "N-parent-mid", 2500);
        open("muslim:26.13", "N-parent-bottom", Integer.MAX_VALUE);
        open("muslim:26.2", "N-child-0", 0);
        open("muslim:26.2", "N-child-mid", 1750);
        open("muslim:26.2", "N-child-bottom", Integer.MAX_VALUE);
    }
}
