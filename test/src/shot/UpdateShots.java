package shot;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.elaraby.hadith.SettingsActivity;
import com.elaraby.hadith.net.Updater;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.Shadows;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The update row in settings, and the dialog the daily check shows when there is a newer
 * version. Renders both: the row as pixels, the dialog as pixels and as text.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class UpdateShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SettingsActivity.class);
        SettingsActivity s = launch(SettingsActivity.class, i, ThemeManager.LIGHT);
        write(s, "UPD-settings-bottom", Integer.MAX_VALUE);

        SettingsActivity d = launch(SettingsActivity.class, i, ThemeManager.DARK);
        write(d, "UPD-settings-bottom-dark", Integer.MAX_VALUE);

        Updater.Info info = new Updater.Info();
        info.versionCode = 18;
        info.versionName = "0.7.0";
        info.url = "https://example.invalid/hadith.apk";
        info.size = 57394600L;

        Updater.promptAndInstall(s, info);
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        if (dialog == null) {
            System.out.println("DIALOG: none shown");
            return;
        }
        ShadowAlertDialog sd = Shadows.shadowOf(dialog);
        System.out.println("DIALOG TITLE: " + sd.getTitle());
        System.out.println("DIALOG MESSAGE: " + sd.getMessage());
        System.out.println("DIALOG BUTTONS: " + (dialog.getButton(AlertDialog.BUTTON_POSITIVE) == null ? "-" : dialog.getButton(AlertDialog.BUTTON_POSITIVE).getText())
                + " / " + (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) == null ? "-" : dialog.getButton(AlertDialog.BUTTON_NEGATIVE).getText()));
        shotDialog(dialog, "UPD-dialog");
    }

    /** The dialog's own window, laid out by hand: it is not part of the activity's tree. */
    private void shotDialog(AlertDialog dialog, String name) throws Exception {
        View root = dialog.getWindow() == null ? null : dialog.getWindow().getDecorView();
        if (root == null) {
            System.out.println("DIALOG SHOT: no decor view");
            return;
        }
        int w = 1080;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = root.getMeasuredHeight();
        root.layout(0, 0, root.getMeasuredWidth(), h);
        if (h <= 0) {
            System.out.println("DIALOG SHOT: zero height");
            return;
        }
        Bitmap bmp = Bitmap.createBitmap(root.getMeasuredWidth(), h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIALOG SHOT: " + root.getMeasuredWidth() + "x" + h);
    }
}
