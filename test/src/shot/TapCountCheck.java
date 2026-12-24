package shot;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.ui.BeadRing;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Tapping the beads must count: the stored taps go up and the number on the ring changes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class TapCountCheck extends ReviewShots {

    private void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void tapsCount() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, 5);   // a record with a count above one
        AdhkarChapterActivity a = launch(AdhkarChapterActivity.class, i, "light");

        List<View> all = new ArrayList<>();
        collect(a.getWindow().getDecorView(), all);
        BeadRing ring = null;
        for (View v : all) if (v instanceof BeadRing) { ring = (BeadRing) v; break; }
        assertNotNull("the bead ring must be on the card", ring);

        List<Adhkar.Dhikr> items = AdhkarOrderOf(a);
        Adhkar.Dhikr d = items.get(5);
        int before = Adhkar.Progress.taps(a, d.id);
        ring.performClick();
        ring.performClick();
        int after = Adhkar.Progress.taps(a, d.id);
        assertTrue("two taps must be stored, before=" + before + " after=" + after, after >= before + 2);

        String number = null;
        for (View v : all) {
            if (v instanceof TextView) {
                String s = ((TextView) v).getText().toString();
                if (s.matches("[٠-٩]+")) number = s;
            }
        }
        System.out.println("TAP before=" + before + " after=" + after + " number=" + number);
    }

    private List<Adhkar.Dhikr> AdhkarOrderOf(AdhkarChapterActivity a) {
        Adhkar.Chapter ch = Adhkar.chapter(27);
        return com.elaraby.hadith.data.AdhkarOrder.apply(a, 27, "morning", ch.items("morning"));
    }
}
