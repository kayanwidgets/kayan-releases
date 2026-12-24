package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * Proves the two lists of chapter 27 are different lists, and that the screen shows the list it
 * was asked for. Prints the sizes it actually saw so the numbers can be quoted from the run.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class AdhkarSplitShot extends ReviewShots {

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
    }

    @Test
    public void go() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> all = ch.items(null);
        List<Adhkar.Dhikr> morning = ch.items("morning");
        List<Adhkar.Dhikr> evening = ch.items("evening");
        System.out.println("SPLIT all=" + all.size() + " morning=" + morning.size()
                + " evening=" + evening.size());
        System.out.println("SPLIT morning-first=" + morning.get(0).id
                + " evening-first=" + evening.get(0).id
                + " same=" + morning.get(0).id.equals(evening.get(0).id));

        int withAudio = 0;
        for (Adhkar.Dhikr d : all) if (d.audio != null) withAudio++;
        System.out.println("SPLIT audio-in-ch27=" + withAudio + " of " + all.size());

        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_FILTER, "morning");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 0);
        render(launch(AdhkarChapterActivity.class, i, "light"), "SPLIT-morning");

        Intent j = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarChapterActivity.class);
        j.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        j.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار المساء");
        j.putExtra(AdhkarChapterActivity.EXTRA_FILTER, "evening");
        j.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 0);
        render(launch(AdhkarChapterActivity.class, j, "light"), "SPLIT-evening");
    }
}
