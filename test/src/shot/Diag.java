package shot;

import android.content.Context;
import android.content.res.Configuration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, manifest = "/workspace/hadith/app/src/main/AndroidManifest.xml", qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class Diag {
    @Test
    public void resources() {
        Context app = RuntimeEnvironment.getApplication();
        System.out.println("pkg=" + app.getPackageName());
        try {
            System.out.println("name=" + app.getResources().getResourceName(0x7f010002));
            System.out.println("color=" + app.getResources().getColor(0x7f010002, app.getTheme()));
        } catch (Throwable t) {
            System.out.println("base lookup failed: " + t);
        }
        Configuration cfg = new Configuration(app.getResources().getConfiguration());
        cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        Context wrapped = app.createConfigurationContext(cfg);
        try {
            System.out.println("wrapped name=" + wrapped.getResources().getResourceName(0x7f010002));
            System.out.println("wrapped color=" + wrapped.getResources().getColor(0x7f010002, app.getTheme()));
        } catch (Throwable t) {
            System.out.println("wrapped lookup failed: " + t);
        }
    }
}
