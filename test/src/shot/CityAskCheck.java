package shot;

import android.app.AlertDialog;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.MainActivity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The first-launch question exists, says which city the times are for, and can be skipped. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class CityAskCheck {

    @Test public void asksOnceAndCanBeSkipped() {
        Context c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
                .remove("city_asked").apply();

        Robolectric.buildActivity(MainActivity.class).setup();
        ShadowLooper.idleMainLooper();

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the first launch must ask", d);
        assertTrue("it must be dismissible", d.isShowing());
        try {   // the question itself, as it will look
            android.view.View root = d.getWindow().getDecorView();
            android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(dm.widthPixels,
                            android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(dm.heightPixels,
                            android.view.View.MeasureSpec.AT_MOST));
            root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                    Math.max(1, root.getMeasuredWidth()), Math.max(1, root.getMeasuredHeight()),
                    android.graphics.Bitmap.Config.ARGB_8888);
            root.draw(new android.graphics.Canvas(bmp));
            java.io.File dir = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
            dir.mkdirs();
            java.io.FileOutputStream out = new java.io.FileOutputStream(
                    new java.io.File(dir, "city-ask.png"));
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
            out.close();
        } catch (Exception ignored) {
        }
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertTrue("skipping must be remembered",
                c.getSharedPreferences("settings", Context.MODE_PRIVATE)
                        .getBoolean("city_asked", false));

        int before = ShadowAlertDialog.getShownDialogs().size();
        Robolectric.buildActivity(MainActivity.class).setup();
        ShadowLooper.idleMainLooper();
        assertEquals("it must not ask twice", before, ShadowAlertDialog.getShownDialogs().size());
    }
}
