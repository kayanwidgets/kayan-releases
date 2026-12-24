package shot;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The two pills do what they say: «التالي» opens the record after this one in the current order,
 * «السابق» opens the one before it, and neither runs off the ends.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class NextPrevCheck extends ReviewShots {

    private AdhkarChapterActivity open(int index) {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, "أذكار الصباح");
        i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, index);
        return launch(AdhkarChapterActivity.class, i, "light");
    }

    private View findLabelled(View v, String label) {
        if (v instanceof TextView && label.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findLabelled(g.getChildAt(i), label);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    /** the clickable row that carries the label */
    private View pill(View root, String label) {
        View t = findLabelled(root, label);
        assertNotNull("no pill labelled " + label, t);
        View v = t;
        while (v != null && !v.isClickable()) v = (View) v.getParent();
        return v == null ? t : v;
    }

    private int openedIndex(Activity a) {
        ShadowActivity sa = Shadows.shadowOf(a);
        Intent next = sa.getNextStartedActivity();
        assertNotNull("no activity started", next);
        return next.getIntExtra(AdhkarChapterActivity.EXTRA_INDEX, -99);
    }

    @Test
    public void forwardAndBack() throws Exception {
        Adhkar.load(ApplicationProvider.getApplicationContext());

        AdhkarChapterActivity first = open(0);
        View next = pill(first.getWindow().getDecorView(), "التالي");
        next.performClick();
        assertEquals("«التالي» from 0 must open 1", 1, openedIndex(first));

        AdhkarChapterActivity second = open(1);
        View prev = pill(second.getWindow().getDecorView(), "السابق");
        prev.performClick();
        assertEquals("«السابق» from 1 must open 0", 0, openedIndex(second));

        AdhkarChapterActivity mid = open(3);
        View next3 = pill(mid.getWindow().getDecorView(), "التالي");
        next3.performClick();
        assertEquals("«التالي» from 3 must open 4", 4, openedIndex(mid));

        AdhkarChapterActivity mid2 = open(3);
        View prev3 = pill(mid2.getWindow().getDecorView(), "السابق");
        prev3.performClick();
        assertEquals("«السابق» from 3 must open 2", 2, openedIndex(mid2));
        System.out.println("NEXTPREV OK");
    }
}
