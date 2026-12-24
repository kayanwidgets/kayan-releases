package shot;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarListActivity;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/** أعداد القوائم والشيب: من البيانات نفسها، مش من الذاكرة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class ProgressChipCheck extends ReviewShots {

    private void render(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int W = 1080, H = 2340;
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888);
        root.draw(new android.graphics.Canvas(bmp));
        java.io.File dir = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static String chip(View v) {
        if (v instanceof TextView) {
            String t = ((TextView) v).getText() == null ? "" : ((TextView) v).getText().toString();
            if (t.contains("أنجزت") || t.contains("ذكرًا")) return t;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String r = chip(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private Intent list(String filter, String title) {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), AdhkarListActivity.class);
        i.putExtra(AdhkarListActivity.EXTRA_FILTER, filter);
        i.putExtra(AdhkarListActivity.EXTRA_TITLE, title);
        return i;
    }

    /** الأرقام العربية-الهندية إلى لاتينية عشان تطلع في الكونسول */
    private static String latin(String s) {
        if (s == null) return "NULL";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else if (ch < 128) b.append(ch);
        }
        return b.toString();
    }

    @Test
    public void numbers() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> m = ch.items("morning"), e = ch.items("evening");
        System.out.println("CHIP morning=" + m.size() + " evening=" + e.size() + " chapterAll=" + ch.items.size());

        Adhkar.Progress.tap(ApplicationProvider.getApplicationContext(), "morning", m.get(0));
        Activity a = launch(AdhkarListActivity.class, list("morning", "أذكار الصباح"), ThemeManager.LIGHT);
        System.out.println("CHIP morningList=" + latin(chip(a.getWindow().getDecorView())));
        render(a, "CHIP-morning");

        Activity b = launch(AdhkarListActivity.class, list("evening", "أذكار المساء"), ThemeManager.LIGHT);
        System.out.println("CHIP eveningList=" + latin(chip(b.getWindow().getDecorView())));
        render(b, "CHIP-evening");
    }
}
