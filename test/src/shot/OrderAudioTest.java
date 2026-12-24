package shot;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Does each card keep its own recording when the reader reorders the list? */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-xxhdpi")
public class OrderAudioTest {

    @Test
    public void reorderKeepsEachCardsOwnAudio() {
        Adhkar.load(ApplicationProvider.getApplicationContext());
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> before = new ArrayList<>(ch.items("morning"));
        System.out.println("ORDER default:");
        for (int i = 0; i < before.size(); i++) {
            System.out.println("  " + i + " " + before.get(i).id + " -> " + before.get(i).audio);
        }
        List<Adhkar.Dhikr> shuffled = new ArrayList<>(before);
        Collections.reverse(shuffled);
        Collections.swap(shuffled, 0, 3);
        AdhkarOrder.save(ApplicationProvider.getApplicationContext(), 27, "morning", shuffled);
        List<Adhkar.Dhikr> after = AdhkarOrder.apply(ApplicationProvider.getApplicationContext(),
                27, "morning", ch.items("morning"));
        System.out.println("ORDER after reorder:");
        boolean ok = after.size() == shuffled.size();
        for (int i = 0; i < after.size(); i++) {
            Adhkar.Dhikr want = shuffled.get(i), got = after.get(i);
            boolean same = want.id.equals(got.id)
                    && (want.audio == null ? got.audio == null : want.audio.equals(got.audio));
            ok &= same;
            System.out.println("  " + i + " " + got.id + " -> " + got.audio + (same ? "" : "   MISMATCH"));
        }
        System.out.println("ORDER RESULT " + (ok ? "OK" : "BROKEN"));
        AdhkarOrder.reset(ApplicationProvider.getApplicationContext(), 27, "morning");
    }
}
