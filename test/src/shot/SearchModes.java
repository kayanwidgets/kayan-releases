package shot;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import com.elaraby.hadith.data.HadithRepository;

import java.util.List;

/** Exercises every search mode the prompt lists and prints what each one returns. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-450dpi")
public class SearchModes {

    @Test
    public void modes() throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        Context app = RuntimeEnvironment.getApplication();
        HadithRepository r = HadithRepository.get(app);
        String[][] cases = {
                {"كلمة", "الصلاة"},
                {"جزء من حديث", "انما الاعمال بالنيات"},
                {"بالتشكيل", "إِنَّمَا الأَعْمَالُ"},
                {"اسم راو", "ابو هريره"},
                {"رقم حديث", "62"},
                {"اسم كتاب", "بدء الوحي"},
                {"اسم باب", "باب كيف كان بدء الوحي"},
        };
        for (String[] c : cases) {
            long t0 = System.nanoTime();
            int n = r.countMatches(c[1], null);
            List<HadithRepository.Hit> hits = r.search(c[1], null, 3, 0);
            long t1 = System.nanoTime();
            String first = hits.isEmpty() ? "-" : hits.get(0).id + " (" + hits.get(0).citation() + ")";
            System.out.println("MODE " + c[0] + " q=[" + c[1] + "] count=" + n
                    + " first=" + first + " ms=" + ((t1 - t0) / 1000000));
        }
        System.out.println("MODE total bukhari=" + r.countIn("bukhari") + " muslim=" + r.countIn("muslim"));
    }
}
