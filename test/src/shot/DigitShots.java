package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.elaraby.hadith.ui.Ui;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** ١٠٠٠٠ in each shipped face, to pick the one where five digits read. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DigitShots {

    @Test
    public void digits() throws Exception {
        Activity a = Robolectric.buildActivity(com.elaraby.hadith.MainActivity.class).setup().get();
        int W = 900, H = 520;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFFBF4E4);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF2B1745);
        p.setTextAlign(Paint.Align.CENTER);
        Typeface[] faces = {
                Typeface.create(Ui.naskh(a), Typeface.BOLD),
                Typeface.create(Ui.cairo(a), Typeface.BOLD),
        };
        String[] names = {"naskh", "cairo", "x"};
        for (int i = 0; i < 2; i++) {
            p.setTypeface(faces[i]);
            p.setTextSize(110);
            c.drawText("١٠٠٠٠", W / 2f, 150 + i * 190, p);
            p.setTextSize(26);
            c.drawText(names[i], W / 2f, 200 + i * 190, p);
        }
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "9e-digits.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote 9e-digits");
    }
}
