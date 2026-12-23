package shot;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.widget.HadithWidget;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The widget at the two cell sizes the launcher gives it, each with its own branch. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final float DENSITY = 2.8125f;

    private void render(Context c, boolean small, int wDp, int hDp, String name) throws Exception {
        RemoteViews rv = HadithWidget.build(c, small);
        FrameLayout host = new FrameLayout(c);
        View v = rv.apply(c, host);
        int w = Math.round(wDp * DENSITY);
        int h = Math.round(hDp * DENSITY);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " " + w + "x" + h + " small=" + small);
    }

    @Test
    public void widget() throws Exception {
        Context app = org.robolectric.RuntimeEnvironment.getApplication();
        for (String mode : new String[]{ThemeManager.LIGHT, ThemeManager.DARK}) {
            ThemeManager.setMode(app, mode);
            String tag = ThemeManager.DARK.equals(mode) ? "dark" : "light";
            render(app, true, 148, 148, "9b-widget-2x2-" + tag);
            render(app, false, 300, 148, "9b-widget-4x2-" + tag);
        }
    }
}
