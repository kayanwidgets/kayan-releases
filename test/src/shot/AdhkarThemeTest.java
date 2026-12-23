package shot;

import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** What each category card will say: chapters and dhikr records per theme, from the dataset. */
public class AdhkarThemeTest {

    @Test
    public void sums() throws Exception {
        String json = new String(Files.readAllBytes(
                new File("/downloads/hisn_adhkar_dataset-933fa5fb.json").toPath()),
                StandardCharsets.UTF_8);
        Adhkar.loadJson(json);
        for (String theme : Adhkar.THEMES) {
            int chapters = 0, dhikr = 0, records = 0;
            for (Adhkar.Chapter ch : Adhkar.chapters()) {
                if (theme.equals(Adhkar.themeOf(ch.num))) {
                    chapters++;
                    dhikr += ch.dhikrCount();
                    records += ch.items.size();
                }
            }
            System.out.println("THEME " + theme + " chapters=" + chapters + " dhikr=" + dhikr
                    + " records=" + records);
        }
    }
}
