package shot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Shows how a hadith with no number, and one whose number is shared, reads on screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NumShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void numberCases() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        String[] ids = {"muslim:u8", "muslim:111.12", "muslim:112.9", "bukhari:62.2"};
        for (String id : ids) {
            Intent d = new Intent(app, HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, id);
            ActivityController<HadithDetailActivity> c = Robolectric.buildActivity(HadithDetailActivity.class, d).setup();
            HadithDetailActivity a = c.get();
            ShadowLooper.idleMainLooper();
            View root = a.getWindow().getDecorView();
            android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
            int W = dm.widthPixels, H = dm.heightPixels;
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
            Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));
            File f = new File(OUT, "num-" + id.replace(':', '-') + ".png");
            FileOutputStream o = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("NUM " + id + " shot=" + f.getName() + " texts=" + texts(root));
        }
        HadithRepository r = HadithRepository.get(app);
        Hadith h = r.get("muslim:u8");
        System.out.println("NUM muslim:u8 number=" + h.number + " abdBaqi=" + h.abdBaqi
                + " citation=[" + h.citation() + "]");
        Hadith h2 = r.get("muslim:111.12");
        System.out.println("NUM muslim:111.12 number=" + h2.number + " abdBaqi=" + h2.abdBaqi
                + " citation=[" + h2.citation() + "]");
    }

    private String texts(View v) {
        List<String> out = new ArrayList<>();
        walk(v, out);
        StringBuilder sb = new StringBuilder();
        for (String s : out) {
            if (sb.length() > 240) break;
            sb.append(s).append(" | ");
        }
        return sb.toString();
    }

    private void walk(View v, List<String> out) {
        if (v instanceof TextView) {
            String t = String.valueOf(((TextView) v).getText()).replace('\n', ' ').trim();
            if (!t.isEmpty()) out.add(t);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
        }
    }
}
