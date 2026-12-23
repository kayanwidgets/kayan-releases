package shot;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;

import com.elaraby.hadith.tasbih.MisbahaView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The real floating misbaha, at its floor, default and ceiling, light and dark. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MisbahaShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void one(android.content.Context ctx, float wdp, String sizeName,
                     String count, boolean night, String countName) throws Exception {
        float d = ctx.getResources().getDisplayMetrics().density;
        int w = Math.round(wdp * d);
        int h = Math.round(wdp * MisbahaView.DH / MisbahaView.DW * d);
        int pad = Math.round(16 * d);
        int W = w + pad * 2, H = h + pad * 2;

        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Bitmap wall = BitmapFactory.decodeFile(night ? "/downloads/busy-dark.png" : "/downloads/busy-light.png");
        c.drawBitmap(wall, null, new android.graphics.Rect(0, 0, W, H), null);

        MisbahaView v = new MisbahaView(ctx);
        v.setNight(night);
        v.setCount(count);
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        c.save();
        c.translate(pad, pad);
        v.draw(c);
        c.restore();

        String name = "misbaha-" + sizeName + "-" + (night ? "dark" : "light") + "-" + countName;
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " " + (int) wdp + "dp -> " + w + "x" + h + "px");
    }

    @Test
    public void shots() throws Exception {
        android.app.Application ctx = org.robolectric.RuntimeEnvironment.getApplication();
        one(ctx, 140, "default", "٤٧", false, "47");
        one(ctx, 140, "default", "٤٧", true, "47");
        one(ctx, 130, "min", "١٠٠٠٠", false, "10000");
        one(ctx, 200, "max", "١٠٠٠٠", true, "10000");
        one(ctx, 140, "default", "١٠٠٠٠", false, "10000");
    }
}
