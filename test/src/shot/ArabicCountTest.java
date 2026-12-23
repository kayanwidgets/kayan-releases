package shot;

import com.elaraby.hadith.data.ArabicText;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Arabic number agreement on the counts the app prints. */
public class ArabicCountTest {

    @Test
    public void agreement() {
        assertEquals("باب واحد", ArabicText.babs(1));
        assertEquals("بابان", ArabicText.babs(2));
        assertEquals("٥ أبواب", ArabicText.babs(5));
        assertEquals("١٠ أبواب", ArabicText.babs(10));
        assertEquals("١١ بابًا", ArabicText.babs(11));
        assertEquals("١٣٢ بابًا", ArabicText.babs(132));
        assertEquals("ذكر واحد", ArabicText.adhkar(1));
        assertEquals("ذكران", ArabicText.adhkar(2));
        assertEquals("٧ أذكار", ArabicText.adhkar(7));
        assertEquals("١٢ ذكرًا", ArabicText.adhkar(12));
        assertEquals("٢٨٦ ذكرًا", ArabicText.adhkar(286));
        System.out.println("AGREE ok: " + ArabicText.babs(1) + " / " + ArabicText.babs(5) + " / "
                + ArabicText.babs(14) + " / " + ArabicText.adhkar(4) + " / " + ArabicText.adhkar(72));
    }
}
