package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.elaraby.hadith.tasbih.PanelView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The floating panel: three sizes, light and dark, ٣٣ and ١٠٠٠٠, on busy wallpapers. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PanelShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private static final float[][] SIZES = {{240, 280}, {260, 300}, {340, 392}};
    private static final String[] SIZE_NAMES = {"min", "default", "max"};

    private float density(android.content.Context c) {
        return c.getResources().getDisplayMetrics().density;
    }

    private static final String LONG = "اللهم صل على محمد وعلى آل محمد كما صليت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد";

    private void one(android.content.Context ctx, float[] size, String sizeName,
                     String count, String target, int pct, boolean night, String countName) throws Exception {
        one(ctx, size, sizeName, "سبحان الله وبحمده", count, target, pct, night, false, countName);
    }

    private void one(android.content.Context ctx, float[] size, String sizeName, String dhikr,
                     String count, String target, int pct, boolean night, boolean paused,
                     String countName) throws Exception {
        float d = density(ctx);
        int w = Math.round(size[0] * d);
        int h = Math.round(size[1] * d);
        int pad = Math.round(14 * d);
        int W = w + pad * 2;
        int H = h + pad * 2;

        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Bitmap wall = BitmapFactory.decodeFile(night ? "/downloads/busy-dark.png" : "/downloads/busy-light.png");
        c.drawBitmap(wall, null, new android.graphics.Rect(0, 0, W, H), null);

        PanelView v = new PanelView(ctx);
        v.setNight(night);
        v.setState(dhikr, count, target, pct, paused);
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);

        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(0x55000000);
        sh.setMaskFilter(new android.graphics.BlurMaskFilter(7f, android.graphics.BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(new android.graphics.RectF(pad, pad + 5, pad + w, pad + h + 5), 18 * d, 18 * d, sh);
        c.save();
        c.translate(pad, pad);
        v.draw(c);
        c.restore();

        String name = "9d-panel-" + sizeName + "-" + (night ? "dark" : "light") + "-" + countName;
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name + " panel=" + (int) size[0] + "x" + (int) size[1] + "dp");
    }

    @Test
    public void panels() throws Exception {
        Activity a = Robolectric.buildActivity(com.elaraby.hadith.MainActivity.class).setup().get();
        android.content.Context ctx = a;
        for (int i = 0; i < SIZES.length; i++) {
            for (boolean night : new boolean[]{false, true}) {
                one(ctx, SIZES[i], SIZE_NAMES[i], "٣٣", "من ٣٣", 100, night, "33");
                one(ctx, SIZES[i], SIZE_NAMES[i], "١٠٠٠٠", "من ١٠٠٠٠", 100, night, "10000");
            }
        }
        // the smallest size at ١٠٠٠٠ twice: short of the goal, then at it with the ring lit
        one(ctx, SIZES[0], SIZE_NAMES[0], "١٠٠٠٠", "من ١٠٠٠٠", 60, false, "10000-before");
        one(ctx, SIZES[0], SIZE_NAMES[0], "١٠٠٠٠", "من ١٠٠٠٠", 100, true, "10000-atgoal");
        // the bar near the end, on the default size
        one(ctx, SIZES[1], SIZE_NAMES[1], "٧٤", "من ١٠٠", 74, false, "near-end");
        one(ctx, SIZES[1], SIZE_NAMES[1], "٧٤", "من ١٠٠", 74, true, "near-end");
        // a long dhikr name on the smallest and the default size, and the paused state
        one(ctx, SIZES[0], SIZE_NAMES[0], LONG, "٣٣", "من ٣٣", 100, false, false, "long-min");
        one(ctx, SIZES[1], SIZE_NAMES[1], LONG, "٣٣", "من ٣٣", 100, false, false, "long-default");
        one(ctx, SIZES[0], SIZE_NAMES[0], "أستغفر الله", "٧", "من ١٠٠", 7, false, true, "paused-min");
    }
}
