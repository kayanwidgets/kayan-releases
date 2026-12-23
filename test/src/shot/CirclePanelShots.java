package shot;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;

import com.elaraby.hadith.tasbih.CirclePanelView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The circular floating panel, big and medium, light and dark. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CirclePanelShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private void one(android.content.Context ctx, float ddp, String sizeName,
                     boolean night, int count) throws Exception {
        float d = ctx.getResources().getDisplayMetrics().density;
        int w = Math.round(ddp * d);
        int pad = Math.round(14 * d);
        int W = w + pad * 2;

        Bitmap bmp = Bitmap.createBitmap(W, W, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Bitmap wall = BitmapFactory.decodeFile(night ? "/downloads/busy-dark.png" : "/downloads/busy-light.png");
        c.drawBitmap(wall, null, new android.graphics.Rect(0, 0, W, W), null);

        CirclePanelView v = new CirclePanelView(ctx);
        v.setNight(night);
        v.setState("سبحان الله وبحمده", count, 10000, "٤٧", "من ١٠٠٠٠");
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, w);
        c.save();
        c.translate(pad, pad);
        v.draw(c);
        c.restore();

        String name = "circle-real-" + sizeName + "-" + (night ? "dark" : "light");
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " " + (int) ddp + "dp");
    }

    @Test
    public void shots() throws Exception {
        android.app.Application ctx = org.robolectric.RuntimeEnvironment.getApplication();
        one(ctx, 340, "340", false, 12);
        one(ctx, 340, "340", true, 12);
        one(ctx, 280, "280", false, 12);
        one(ctx, 280, "280", true, 12);
    }
}
