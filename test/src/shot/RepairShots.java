package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.ArabicText;
import com.elaraby.hadith.ui.Ui;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Three references before and after the narrow rule, as pixels, so the words can be read. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
public class RepairShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void go() throws Exception {
        String json = new String(java.nio.file.Files.readAllBytes(
                new File("/downloads/hisn_adhkar_dataset-933fa5fb.json").toPath()),
                "UTF-8");
        com.elaraby.hadith.data.Adhkar.loadJson(json);

        Activity a = launch(com.elaraby.hadith.MainActivity.class, null,
                com.elaraby.hadith.ui.ThemeManager.LIGHT);
        LinearLayout page = Ui.column(a);
        page.setBackgroundColor(0xFFFFFFFF);
        Ui.pad(page, a, 20, 20, 20, 20);

        String[] ids = {"dhikr-077", "dhikr-002", "dhikr-098"};
        for (String id : ids) {
            String before = com.elaraby.hadith.data.Adhkar.byId(id).reference;
            TextView h = Ui.text(a, id + "  BEFORE", 14, com.elaraby.hadith.R.color.brand, true);
            page.addView(h);
            TextView b = Ui.text(a, before, 15, com.elaraby.hadith.R.color.text_primary, false);
            b.setTypeface(Ui.naskh(a));
            b.setLineSpacing(Ui.dp(a, 5), 1f);
            page.addView(b);
            TextView h2 = Ui.text(a, id + "  AFTER", 14, com.elaraby.hadith.R.color.brand, true);
            Ui.margin(h2, a, 0, 10, 0, 0);
            page.addView(h2);
            TextView af = Ui.text(a, ArabicText.repairSpacing(before), 15,
                    com.elaraby.hadith.R.color.text_primary, false);
            af.setTypeface(Ui.naskh(a));
            af.setLineSpacing(Ui.dp(a, 5), 1f);
            page.addView(af);
            View rule = new View(a);
            rule.setBackgroundColor(0xFFDDDDDD);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 1);
            rp.topMargin = Ui.dp(a, 12);
            page.addView(rule, rp);
        }

        int w = 1080;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = page.getMeasuredHeight();
        page.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, "REPAIR-before-after.png"))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        System.out.println("REPAIR shot " + w + "x" + h);
    }
}
