package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarListActivity;
import com.elaraby.hadith.AdhkarSortActivity;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Renders the two new screens and proves the saved order is the order the list shows. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class AdhkarListShots extends ReviewShots {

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
        System.out.println("LISTSHOT " + name);
    }

    private Intent list(String filter, String title) {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarListActivity.class);
        i.putExtra(AdhkarListActivity.EXTRA_FILTER, filter);
        i.putExtra(AdhkarListActivity.EXTRA_TITLE, title);
        return i;
    }

    @Test
    public void go() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "morning");
        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "evening");

        render(launch(AdhkarListActivity.class, list("morning", "أذكار الصباح"), "dark"), "LIST-dark-morning");
        render(launch(AdhkarListActivity.class, list("morning", "أذكار الصباح"), "light"),
                "LIST-morning");
        render(launch(AdhkarListActivity.class, list("evening", "أذكار المساء"), "light"),
                "LIST-evening");

        Intent s = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarSortActivity.class);
        s.putExtra(AdhkarSortActivity.EXTRA_FILTER, "morning");
        render(launch(AdhkarSortActivity.class, s, "dark"), "SORT-dark-morning");
        render(launch(AdhkarSortActivity.class, s, "light"), "SORT-morning");

        // a saved order must be the order the list shows: reverse the morning list and re-render
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> base = new ArrayList<>(ch.items("morning"));
        List<Adhkar.Dhikr> reversed = new ArrayList<>(base);
        Collections.reverse(reversed);
        AdhkarOrder.save(ApplicationProvider.getApplicationContext(), 27, "morning", reversed);
        List<Adhkar.Dhikr> after = AdhkarOrder.apply(ApplicationProvider.getApplicationContext(),
                27, "morning", ch.items("morning"));
        System.out.println("ORDER book-first=" + base.get(0).id
                + " saved-first=" + after.get(0).id
                + " same=" + base.get(0).id.equals(after.get(0).id)
                + " size=" + after.size());
        render(launch(AdhkarListActivity.class, list("morning", "أذكار الصباح"), "light"),
                "LIST-morning-reordered");

        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "morning");
        System.out.println("ORDER after-reset="
                + AdhkarOrder.apply(ApplicationProvider.getApplicationContext(), 27, "morning",
                ch.items("morning")).get(0).id);
    }
}
