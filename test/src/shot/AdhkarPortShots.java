package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarActivity;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders the ported library and prints, for the morning list, which recording each card plays —
 * before a reorder, after three cards are moved, and after a reset. The point is to show that the
 * file follows the dhikr and not the slot.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "w360dp-h740dp-xxhdpi")
public class AdhkarPortShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final int W = 1080, H = 2340;

    private void render(android.app.Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("PORT shot " + name);
    }

    private void dump(String tag, List<Adhkar.Dhikr> list) {
        for (int i = 0; i < list.size(); i++) {
            Adhkar.Dhikr d = list.get(i);
            System.out.println("ORDER " + tag + " #" + (i + 1) + " " + d.id + " -> "
                    + (d.audio == null ? "SILENT" : d.audio.substring(d.audio.lastIndexOf('/') + 1))
                    + "  | " + d.text.replace('\n', ' ').substring(0, Math.min(34, d.text.length())));
        }
    }

    @Test
    public void go() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "morning");
        render(launch(AdhkarActivity.class, null, "light"), "LIBRARY-port-light");
        render(launch(AdhkarActivity.class, null, "dark"), "LIBRARY-port-dark");

        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> base = new ArrayList<>(ch.items("morning"));
        dump("book", base);

        // move three cards the way the sort screen does: saved order, then read back through it
        List<Adhkar.Dhikr> moved = new ArrayList<>(base);
        Adhkar.Dhikr a = moved.remove(0);
        moved.add(4, a);
        Adhkar.Dhikr b = moved.remove(moved.size() - 1);
        moved.add(1, b);
        Adhkar.Dhikr c = moved.remove(9);
        moved.add(0, c);
        AdhkarOrder.save(ApplicationProvider.getApplicationContext(), 27, "morning", moved);

        List<Adhkar.Dhikr> after = AdhkarOrder.apply(ApplicationProvider.getApplicationContext(),
                27, "morning", ch.items("morning"));
        dump("reordered", after);

        boolean sameSequence = true;
        for (int i = 0; i < after.size(); i++) {
            if (!after.get(i).id.equals(moved.get(i).id)) sameSequence = false;
        }
        System.out.println("ORDER reordered-matches-saved=" + sameSequence);

        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "morning");
        dump("reset", AdhkarOrder.apply(ApplicationProvider.getApplicationContext(), 27,
                "morning", ch.items("morning")));
    }
}
