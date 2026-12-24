package shot;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** صباح and مساء are two lists: finishing one must never finish the other. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class ScopeCheck {

    @Test public void eveningStartsCleanAfterMorning() {
        Context c = ApplicationProvider.getApplicationContext();
        Adhkar.load(c);
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> morning = ch.items("morning");
        List<Adhkar.Dhikr> evening = ch.items("evening");

        for (Adhkar.Dhikr d : morning) {
            if (d.isInstruction()) continue;
            for (int i = 0; i < 200 && !Adhkar.Progress.done(c, "morning", d); i++) {
                Adhkar.Progress.tap(c, "morning", d);
            }
            assertTrue("morning record finished: " + d.id, Adhkar.Progress.done(c, "morning", d));
        }

        int dirty = 0;
        for (Adhkar.Dhikr d : evening) {
            if (d.isInstruction()) continue;
            if (Adhkar.Progress.done(c, "evening", d) || Adhkar.Progress.taps(c, "evening", d.id) != 0) {
                dirty++;
                System.out.println("SCOPE dirty " + d.id + " taps=" + Adhkar.Progress.taps(c, "evening", d.id));
            }
        }
        System.out.println("SCOPE morningDone=" + morning.size() + " eveningDirty=" + dirty);
        assertEquals("every evening counter starts at zero", 0, dirty);

        // and the shared records really are shared records
        int shared = 0;
        for (Adhkar.Dhikr m : morning) for (Adhkar.Dhikr e : evening) if (m.id.equals(e.id)) shared++;
        System.out.println("SCOPE sharedRecords=" + shared);
        assertTrue("the two lists do share records", shared > 0);

        // the chapter-wide reset clears only its own list
        Adhkar.Progress.resetScope(c, "morning", morning);
        assertFalse(Adhkar.Progress.done(c, "morning", morning.get(0)));
        System.out.println("SCOPE reset ok");
    }
}
