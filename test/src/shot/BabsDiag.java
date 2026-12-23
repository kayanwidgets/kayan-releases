package shot;

import com.elaraby.hadith.data.HadithRepository;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/** The count a باب row shows, straight from the repository the screen uses. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class BabsDiag {

    @Test
    public void counts() {
        HadithRepository repo = HadithRepository.get(
                org.robolectric.RuntimeEnvironment.getApplication());
        int[][] picks = {{0, 2}, {0, 10}, {0, 78}, {1, 2}, {1, 44}, {1, 10}};
        String[] colls = {"bukhari", "muslim"};
        for (int[] p : picks) {
            String coll = colls[p[0]];
            List<HadithRepository.Bab> babs = repo.babs(coll, p[1]);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < Math.min(4, babs.size()); i++) {
                HadithRepository.Bab x = babs.get(i);
                b.append("[").append(x.n).append(" ").append(x.count).append("] ");
            }
            System.out.println("DIAG " + coll + " kitab " + p[1] + " babs=" + babs.size() + " first: " + b);
        }
    }
}
