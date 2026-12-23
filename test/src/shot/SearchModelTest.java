package shot;

import com.elaraby.hadith.data.HadithRepository;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** What the search actually returns for the two words in the report, row by row. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SearchModelTest {

    @Test
    public void counts() {
        HadithRepository repo = HadithRepository.get(RuntimeEnvironment.getApplication());
        for (String q : new String[]{"الصبر", "الحمد", "الصبرة"}) {
            List<HadithRepository.Hit> hits =
                    repo.search(q, null, HadithRepository.SORT_RELEVANCE, 200, 0);
            int bab = 0, body = 0, withoutWord = 0;
            for (HadithRepository.Hit h : hits) {
                if (h.fromBab) bab++;
                else body++;
                String t = (h.text == null ? "" : h.text);
                if (!t.contains(q)) withoutWord++;
            }
            System.out.println("SEARCH " + q + ": returned=" + hits.size()
                    + " body=" + body + " fromBab=" + bab
                    + " rowsWithoutTheWord=" + withoutWord
                    + " countMatches=" + repo.countMatches(q, null));
        }
    }
}
