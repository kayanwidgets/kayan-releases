package shot;

import com.elaraby.hadith.data.ArabicText;

import org.junit.Test;

/** The reference strings' broken spacing, and the display-only repair for it. */
public class RepairSpacingTest {

    @Test
    public void repair() {
        String[] in = {
                "مَن ْ ق َ الَ ذ َ ل ِ كَ دُبُرَ كُلِّ صَلاةٍ",
                "مسلم (1/418) برقم (597) ، وفيه: «مَن ْ ق َ الَ ذ َ ل ِ كَ»",
                "أقر وأعترف.",
        };
        for (String s : in) {
            String out = ArabicText.repairSpacing(s);
            System.out.println("REPAIR in : " + s);
            System.out.println("REPAIR out: " + out);
            if (out.contains(" ْ") || out.contains(" َ") || out.contains(" ِ")) {
                throw new AssertionError("a haraka is still alone: " + out);
            }
        }
        System.out.println("REPAIR done");
    }
}
