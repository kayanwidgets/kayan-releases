package shot;

import android.graphics.Bitmap;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.share.ShareCard;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** Renders the share card itself, so the picture can be looked at pixel for pixel. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-ldrtl-xxhdpi")
public class CardShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    @Test
    public void render() throws Exception {
        HadithRepository repo = HadithRepository.get(RuntimeEnvironment.getApplication());
        String[] ids = {"bukhari:1", "bukhari:5027", "muslim:45"};
        for (String id : ids) {
            Hadith h = repo.get(id);
            if (h == null) {
                System.out.println("MISSING " + id);
                continue;
            }
            Bitmap b = ShareCard.build(RuntimeEnvironment.getApplication(), h);
            File f = new File(OUT, "card-" + id.replace(':', '-') + ".png");
            FileOutputStream o = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("WROTE " + f.getAbsolutePath() + " " + b.getWidth() + "x" + b.getHeight());
        }
    }
}
