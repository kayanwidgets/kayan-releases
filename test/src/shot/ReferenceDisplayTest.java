package shot;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.ReferenceText;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** How many references repeat the dhikr above them, and how many keep their whole text. */
public class ReferenceDisplayTest {

    @Test
    public void counts() throws Exception {
        String json = new String(Files.readAllBytes(
                new File("/downloads/hisn_adhkar_dataset-933fa5fb.json").toPath()),
                StandardCharsets.UTF_8);
        Adhkar.loadJson(json);
        int withVafih = 0, trimmed = 0, kept = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            for (Adhkar.Dhikr d : ch.items) {
                if (d.reference == null) continue;
                if (d.reference.indexOf("وفيه") < 0) continue;
                withVafih++;
                String shown = ReferenceText.display(d);
                if (shown.equals(d.reference.trim())) {
                    kept++;
                    System.out.println("REF kept " + d.id);
                } else {
                    trimmed++;
                    System.out.println("REF trimmed " + d.id);
                }
            }
        }
        System.out.println("REF withVafih=" + withVafih + " trimmed=" + trimmed + " kept=" + kept);
    }
}
