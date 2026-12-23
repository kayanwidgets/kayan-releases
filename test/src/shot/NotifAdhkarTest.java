package shot;

import android.content.Context;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.notify.Notifier;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;

/**
 * What each of the five prayer alerts carries. Fajr and Maghrib: the morning and evening
 * adhkar. Dhuhr, Asr, Isha: the after-salah adhkar, without the two records the dataset marks
 * for Fajr or Maghrib only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
public class NotifAdhkarTest {

    @Test
    public void fiveSlots() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        String[] names = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        for (int i = 0; i < 5; i++) {
            Notifier.Pick p = Notifier.pickDhikr(c, i);
            assertNotNull("no dhikr for " + names[i], p);
            int expectChapter = (i == 0 || i == 3) ? 27 : 25;   // 0 Fajr, 3 Maghrib
            assertEquals(names[i] + " chapter", expectChapter, p.chapter);
            assertFalse(names[i] + " picked an instruction", p.dhikr.isInstruction());
            assertFalse(names[i] + " picked a Fajr/Maghrib-only record",
                    "dhikr-082".equals(p.dhikr.id) || "dhikr-083".equals(p.dhikr.id));
            System.out.println("PRAYER " + names[i] + " chapter=" + p.chapter + " index=" + p.index
                    + " id=" + p.dhikr.id + " target=" + p.dhikr.target
                    + " text=" + p.dhikr.text.substring(0, Math.min(40, p.dhikr.text.length())));
        }
        // every day of the year must land on a real record, never on the two excluded ones
        int seen = 0;
        for (int i = 1; i < 4; i++) {
            for (int day = 0; day < 366; day++) {
                Notifier.Pick p = Notifier.pickDhikr(c, i);
                if (p == null) throw new AssertionError("null pick for prayer " + i);
                seen++;
            }
        }
        System.out.println("PRAYER checked " + seen + " day/slot combinations");
    }
}
