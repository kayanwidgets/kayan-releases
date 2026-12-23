package shot;

import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The dataset as the app parses it: counts, chapters, and which records get a target. */
public class AdhkarDataTest {

    private static final String ASSET = "/downloads/hisn_adhkar_dataset-933fa5fb.json";

    @Test
    public void datasetParses() throws Exception {
        String json = new String(Files.readAllBytes(new File(ASSET).toPath()), StandardCharsets.UTF_8);
        Adhkar.loadJson(json);
        System.out.println("ADHKAR chapters=" + Adhkar.chapterCount()
                + " records=" + Adhkar.recordCount()
                + " dhikr=" + Adhkar.dhikrCount());
        assertEquals(132, Adhkar.chapterCount());
        assertEquals(293, Adhkar.recordCount());
        assertEquals(286, Adhkar.dhikrCount());

        Map<String, Integer> want = new LinkedHashMap<>();
        want.put("dhikr-041", 3);
        want.put("dhikr-049", 3);
        want.put("dhikr-077", 33);
        want.put("dhikr-082", 10);
        want.put("dhikr-095", 4);
        want.put("dhikr-097", 3);
        want.put("dhikr-098", 7);
        want.put("dhikr-101", 3);
        want.put("dhikr-102", 3);
        want.put("dhikr-106", 100);
        want.put("dhikr-107", 1);   // two counts offered: at least once, never zero
        want.put("dhikr-108", 100);
        want.put("dhikr-109", 3);
        want.put("dhikr-111", 100);
        want.put("dhikr-112", 3);
        want.put("dhikr-113", 10);
        want.put("dhikr-124", 33);
        want.put("dhikr-133", 3);
        want.put("dhikr-151", 3);
        want.put("dhikr-171", 7);
        want.put("dhikr-089", 3);   // the three Quls are read together three times
        want.put("dhikr-090", 3);
        want.put("dhikr-091", 3);   // count buried in the text, and read together
        want.put("dhikr-117", 3);   // count buried in the text
        want.put("dhikr-075", 1);   // bracket repeats one clause, so the record counts once
        int withCount = 0, withTarget = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            for (Adhkar.Dhikr d : ch.items) {
                if (d.countText == null) continue;
                withCount++;
                if (d.target > 0) withTarget++;
                Integer expect = want.get(d.id);
                System.out.println("COUNT " + d.id + " text=" + d.countText + " target=" + d.target
                        + (expect == null ? "" : " expect=" + expect));
                if (expect != null) assertEquals("target for " + d.id, (int) expect, d.target);
            }
        }
        System.out.println("ADHKAR withCount=" + withCount + " withTarget=" + withTarget);
        assertEquals(22, withCount);
        assertEquals(22, withTarget);

        int noTarget = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters())
            for (Adhkar.Dhikr d : ch.items)
                if (!d.isInstruction() && d.target < 1) noTarget++;
        assertEquals("every dhikr has a target of at least one", 0, noTarget);

        int stranded = 0;
        Map<Integer, String> seen = new LinkedHashMap<>();
        int unmapped = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            if (ch.items.isEmpty()) stranded++;
            String t = Adhkar.themeOf(ch.num);
            if (t == null) unmapped++;
            else {
                assertTrue("bab " + ch.num + " in two themes", !seen.containsKey(ch.num));
                seen.put(ch.num, t);
            }
        }
        System.out.println("ADHKAR emptyChapters=" + stranded + " unmappedChapters=" + unmapped
                + " themed=" + seen.size());
        assertEquals(0, stranded);
        assertEquals(132, seen.size() + unmapped);
        System.out.println("ADHKAR ch27=" + Adhkar.chapter(27).dhikrCount()
                + " ch25=" + Adhkar.chapter(25).dhikrCount());
    }
}
