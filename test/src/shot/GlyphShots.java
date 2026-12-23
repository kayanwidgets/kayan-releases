package shot;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;

import com.elaraby.hadith.ui.ListRow;
import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.ui.Ui;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** A chapter title carrying ﷺ, drawn the way the list draws it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GlyphShots {

    @Test
    public void honourificInATitle() throws Exception {
        Activity c = org.robolectric.Robolectric.buildActivity(
                com.elaraby.hadith.MainActivity.class).setup().get();
        ThemeManager.setMode(c, ThemeManager.DARK);
        LinearLayout col = Ui.column(c);
        col.setBackgroundColor(Ui.color(c, com.elaraby.hadith.R.color.bg));
        int pad = Ui.dp(c, 14);
        col.setPadding(pad, pad, pad, pad);
        String[] titles = {
                "باب: حب الرسول \uFDFA من الإيمان",
                "باب قول النبي \uFDFA أنا أعلمكم بالله",
                "باب: دعاؤكم إيمانكم",
        };
        for (String s : titles) col.addView(ListRow.build(c, s, "7 حديث", true, v -> { }));

        int w = Math.round(384 * 2.8125f);
        int h = Math.round(260 * 2.8125f);
        col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        col.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        col.draw(new Canvas(bmp));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "9c-glyph-title.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("DIAG wrote 9c-glyph-title");
    }
}
