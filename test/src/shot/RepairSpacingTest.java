package shot;

import com.elaraby.hadith.data.ArabicText;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The 26 reference strings' encoding artefact: before and after, and the other 267 untouched. */
public class RepairSpacingTest {

    @Test
    public void repair() throws Exception {
        String json = new String(Files.readAllBytes(
                new File("/downloads/hisn_adhkar_dataset-933fa5fb.json").toPath()),
                StandardCharsets.UTF_8);
        com.elaraby.hadith.data.Adhkar.loadJson(json);

        String[] show = {"dhikr-077", "dhikr-002", "dhikr-098"};
        for (String id : show) {
            String before = com.elaraby.hadith.data.Adhkar.byId(id).reference;
            System.out.println("REF " + id + " BEFORE: " + before);
            System.out.println("REF " + id + " AFTER : " + ArabicText.repairSpacing(before));
        }

        int changed = 0, same = 0;
        for (com.elaraby.hadith.data.Adhkar.Chapter ch : com.elaraby.hadith.data.Adhkar.chapters()) {
            for (com.elaraby.hadith.data.Adhkar.Dhikr d : ch.items) {
                if (d.reference == null) continue;
                String after = ArabicText.repairSpacing(d.reference);
                if (after.equals(d.reference)) same++;
                else changed++;
            }
        }
        System.out.println("REF changed=" + changed + " untouched=" + same);
    }
}
