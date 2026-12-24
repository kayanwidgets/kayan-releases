package shot;

import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;

/** every card's derived repetition target, beside the count text the book prints */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class TargetsDump {
    @Test
    public void dump() throws Exception {
        Adhkar.load(RuntimeEnvironment.getApplication());
        Adhkar.Chapter ch = Adhkar.chapter(27);
        String out = System.getProperty("shots.dir", "/tmp/shots") + "/targets.txt";
        PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(out)), "UTF-8"), true);
        for (String f : new String[]{"morning", "evening"}) {
            for (Adhkar.Dhikr d : ch.items(f)) {
                pw.println(f + " " + d.id + " target=" + d.target + " countText=" + d.countText);
            }
        }
        pw.close();
        System.out.println("TARGETS written");
    }
}
