package shot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.share.ShareCard;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** The share card drawn with a real activity context, and a plain canvas sanity check. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class ShareShotTest extends ReviewShots {

    @Test
    public void rendersInsideAnActivity() throws Exception {
        android.content.Intent i = new android.content.Intent(
                org.robolectric.RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:2731");
        HadithDetailActivity a = launch(HadithDetailActivity.class, i, ThemeManager.LIGHT);
        for (int k = 0; k < 5; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(200);
        }

        // sanity: a plain canvas fill, to know whether drawing works at all here
        Bitmap probe = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        new Canvas(probe).drawColor(Color.RED);
        System.out.println("SHARE probe px=" + Integer.toHexString(probe.getPixel(10, 10)));

        HadithRepository repo = HadithRepository.get(a);
        Hadith h = repo.get("bukhari:2731");
        List<Bitmap> pages = ShareCard.buildPages(a, h);
        Bitmap p = pages.get(0);
        System.out.println("SHARE pages=" + pages.size() + " size=" + p.getWidth() + "x" + p.getHeight()
                + " px(10,10)=" + Integer.toHexString(p.getPixel(10, 10))
                + " px(mid)=" + Integer.toHexString(p.getPixel(p.getWidth() / 2, p.getHeight() / 2)));
        File f = new File("/downloads/share-page1.png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            p.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
