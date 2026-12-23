package shot;

import android.content.Intent;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The Muslim sharh card when the commentary is on the isnad, not on the matn. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class IsnadScopeShots extends ReviewShots {

    private void open(String id, String name, int scroll) throws Exception {
        Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, id);
        write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), name, scroll);
    }

    @Test
    public void go() throws Exception {
        open("muslim:2", "LBL-isnad", 3100);
        open("muslim:6", "LBL-bab", 3100);
        open("muslim:13", "LBL-abridged", 3100);
        open("muslim:1", "LBL-own", 3100);
    }
}
