package shot;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;

/** After the collation: what each affected row now says on screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-450dpi")
public class CollationCheck {

    @Test
    public void rows() throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        Context app = RuntimeEnvironment.getApplication();
        java.io.File db = app.getDatabasePath("hadith.db");
        System.out.println("CHECK installed db existed=" + db.exists() + " size=" + (db.exists() ? db.length() : -1));
        if (db.exists()) db.delete();
        new java.io.File(db.getPath() + ".stamp").delete();
        try { com.elaraby.hadith.data.ContentDb.ensureInstalled(app); } catch (Exception e) { System.out.println("CHECK install failed " + e); }
        System.out.println("CHECK after install size=" + db.length() + " version=" + com.elaraby.hadith.data.ContentDb.CONTENT_VERSION);
        HadithRepository r = HadithRepository.get(app);
        String[] ids = {"bukhari:3027", "bukhari:3028", "bukhari:4033", "bukhari:4034",
                "bukhari:4513", "bukhari:4515", "bukhari:6591", "bukhari:6592",
                "bukhari:7123", "bukhari:7125", "bukhari:7126"};
        for (String id : ids) {
            Hadith h = r.get(id);
            if (h == null) {
                System.out.println("CHECK " + id + " GONE");
                continue;
            }
            String t = h.text == null ? "" : h.text.replace('\n', ' ');
            System.out.println("CHECK " + id + " shows=" + h.citation()
                    + " words=" + t.split("\\s+").length
                    + " head=" + t.substring(0, Math.min(50, t.length())));
        }
        System.out.println("CHECK total bukhari=" + r.countIn("bukhari") + " muslim=" + r.countIn("muslim"));
    }
}
