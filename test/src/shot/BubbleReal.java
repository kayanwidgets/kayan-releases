package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import com.elaraby.hadith.tasbih.CirclePanelView;

import java.io.File;
import java.io.FileOutputStream;

/** Renders the REAL floating-bubble view (CirclePanelView) at each approved size. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BubbleReal {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void one(float density, int dp, boolean night, String name) throws Exception {
        int px = Math.round(dp * density);
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        CirclePanelView v = new CirclePanelView(ctx);
        v.setNight(night);
        v.setState("\u0633\u0628\u062d\u0627\u0646 \u0627\u0644\u0644\u0647", 23, 33,
                "\u0662\u0663", "\u0645\u0646 \u0663\u0663");
        int spec = View.MeasureSpec.makeMeasureSpec(px, View.MeasureSpec.EXACTLY);
        v.measure(spec, spec);
        v.layout(0, 0, px, px);
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0x00000000);
        v.draw(c);
        File f = new File(OUT, name);
        FileOutputStream o = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("WROTE " + f.getAbsolutePath() + " " + px + "px");
    }

    @Test public void go() throws Exception {
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        float d = ctx.getResources().getDisplayMetrics().density;
        for (int dp : new int[]{240, 200, 160, 120, 104, 88, 72, 56}) {
            one(d, dp, false, ("real-bubble-" + Integer.toString(dp) + ".png"));
        }
        one(d, 240, true, "real-bubble-240-dark.png");
        one(d, 88, true, "real-bubble-88-dark.png");
        one(d, 56, true, "real-bubble-56-dark.png");
    }
}
