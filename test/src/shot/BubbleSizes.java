package shot;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import com.elaraby.hadith.tasbih.BubbleArt;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BubbleSizes {
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final String BG = System.getProperty("shots.bg", "/tmp/shotsN/R393-home-L.png");
    private static final int W = 1105, H = 2455;

    private Bitmap bg(Bitmap src) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFFBF8F3);
        if (src != null) c.drawBitmap(src, new Rect(0, 0, src.getWidth(), src.getHeight()), new Rect(0, 0, W, H), null);
        return bmp;
    }

    private void bubble(Canvas c, float d, float x, float y, float w, boolean dark) {
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(0x66000000);
        sh.setMaskFilter(new android.graphics.BlurMaskFilter(3f * d, android.graphics.BlurMaskFilter.Blur.NORMAL));
        c.drawCircle(x + w / 2f, y + w / 2f + 2 * d, w / 2f, sh);
        c.save();
        c.translate(x, y);
        BubbleArt.draw(c, w, w, BubbleArt.STYLE_BEAD, "\u0662\u0663", Typeface.DEFAULT, dark);
        c.restore();
        float badge = Math.min(Math.max(14 * d, w * 0.30f), 26 * d);
        BubbleArt.closeBadge(c, x - badge * 0.18f, y - badge * 0.18f, badge, dark);
    }

    private void save(Bitmap bmp, String name) throws Exception {
        File f = new File(OUT, name);
        FileOutputStream o = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void go() throws Exception {
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        float d = ctx.getResources().getDisplayMetrics().density;
        Bitmap src = BitmapFactory.decodeFile(BG);
        int[] sizes = {56, 88, 240};
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i];
            Bitmap bmp = bg(src);
            Canvas c = new Canvas(bmp);
            float w = s * d;
            bubble(c, d, W - w - 12 * d, H * 0.50f, w, false);
            save(bmp, "SIZE-" + s + ".png");
        }
        int[][] spots = {{0, 0, 56}, {1, 0, 88}, {0, 1, 88}, {1, 1, 240}};
        for (int i = 0; i < spots.length; i++) {
            int s = spots[i][2];
            Bitmap bmp = bg(src);
            Canvas c = new Canvas(bmp);
            float w = s * d;
            float x = spots[i][0] == 0 ? 8 * d : W - w - 8 * d;
            float y = spots[i][1] == 0 ? H * 0.08f : H * 0.76f;
            bubble(c, d, x, y, w, false);
            save(bmp, "POS-" + i + ".png");
        }
    }
}
