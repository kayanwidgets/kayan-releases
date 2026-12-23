package shot;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import com.elaraby.hadith.tasbih.BubbleArt;
import com.elaraby.hadith.ui.Ui;

import java.io.File;
import java.io.FileOutputStream;

/** Four bubble shapes, smallest and largest, over busy light and dark backgrounds. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BubbleShots {

    private static final int W = 1400, H = 1000;
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private float dp(android.content.Context c) {
        return c.getResources().getDisplayMetrics().density;
    }

    private void place(Canvas c, android.content.Context ctx, int style, float x, float y,
                       float wDp, float hDp, String text, Typeface face, boolean dark, boolean zoom) {
        float d = dp(ctx) * (zoom ? 1.9f : 1f);
        float w = wDp * d, h = hDp * d;
        // soft shadow so it separates from a busy wallpaper
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(0x66000000);
        sh.setMaskFilter(new android.graphics.BlurMaskFilter(6f * d / 2.8f, android.graphics.BlurMaskFilter.Blur.NORMAL));
        if (style == BubbleArt.STYLE_CAPSULE || style == BubbleArt.STYLE_CAPSULE_CHEVRON) {
            c.drawRoundRect(new android.graphics.RectF(x, y + 3 * d / 2.8f, x + w, y + h + 3 * d / 2.8f),
                    h / 2f, h / 2f, sh);
        } else {
            c.drawCircle(x + w / 2f, y + h / 2f + 3 * d / 2.8f, w / 2f, sh);
        }
        c.save();
        c.translate(x, y);
        BubbleArt.draw(c, w, h, style, text, face, dark);
        c.restore();
        float badge = Math.min(Math.max(14 * d, Math.min(w, h) * 0.30f), 26 * d);
        BubbleArt.closeBadge(c, x - badge * 0.18f, y - badge * 0.18f, badge, dark);
    }

    private void option(android.content.Context ctx, int style, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Bitmap light = BitmapFactory.decodeFile("/downloads/busy-light.png");
        Bitmap dark = BitmapFactory.decodeFile("/downloads/busy-dark.png");
        c.drawBitmap(light, null, new android.graphics.Rect(0, 0, W, 480), null);
        c.drawBitmap(dark, null, new android.graphics.Rect(0, 480, W, H), null);

        Typeface face = Ui.naskh(ctx);
        boolean capsule = style == BubbleArt.STYLE_CAPSULE || style == BubbleArt.STYLE_CAPSULE_CHEVRON;
        float minW = capsule ? BubbleArt.MIN_CAPSULE_W : BubbleArt.MIN_DP;
        float minH = capsule ? BubbleArt.MIN_CAPSULE_H : BubbleArt.MIN_DP;
        float maxW = capsule ? 178 : BubbleArt.MAX_DP;
        float maxH = capsule ? 76 : BubbleArt.MAX_DP;

        float d = dp(ctx);
        place(c, ctx, style, 150, 120, minW, minH, "٣٣", face, false, false);
        place(c, ctx, style, 470, 100, maxW, maxH, "٣٣", face, false, false);
        place(c, ctx, style, 980, 120, minW, minH, "١٠٠٠٠", face, false, false);
        place(c, ctx, style, 150, 560, minW, minH, "٣٣", face, true, false);
        place(c, ctx, style, 470, 540, maxW, maxH, "٣٣", face, true, false);
        place(c, ctx, style, 980, 560, minW, minH, "١٠٠٠٠", face, true, false);
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote " + name);
    }

    @Test
    public void fourShapes() throws Exception {
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        option(ctx, BubbleArt.STYLE_RING, "95-bubble-1-ring");
        option(ctx, BubbleArt.STYLE_BEAD, "95-bubble-2-bead");
        option(ctx, BubbleArt.STYLE_CAPSULE_CHEVRON, "95-bubble-3-capsule-chevron");
        option(ctx, BubbleArt.STYLE_CAPSULE, "95-bubble-4-capsule");
    }
}
