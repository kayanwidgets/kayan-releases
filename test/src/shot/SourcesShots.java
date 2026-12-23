package shot;

import android.app.Activity;
import android.content.Intent;

import com.elaraby.hadith.SourcesActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SourcesShots extends ReviewShots {

    private void open(String mode, String name, int offset) throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SourcesActivity.class);
        write(launch(SourcesActivity.class, i, mode), name, offset);
    }

    @Test
    public void go() throws Exception {
        open(ThemeManager.LIGHT, "SRC-0", 0);
        open(ThemeManager.LIGHT, "SRC-1", 1200);
        open(ThemeManager.DARK, "SRC-dark", 0);
    }
}
