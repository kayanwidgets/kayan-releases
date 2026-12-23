package shot;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;

import com.elaraby.hadith.R;
import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Text typed into the field after the screen is laid out, which is what he did: the keyboard
 * was up and he typed. Setting the query through the intent happens before any width exists,
 * so it does not exercise the same path.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SearchTypedShots extends ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");
    private static final String TAG = System.getProperty("tag", "T");

    @Test
    public void go() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        SearchActivity a = launch(SearchActivity.class, i, ThemeManager.LIGHT);
        for (int k = 0; k < 4; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(250);
        }
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1440, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 1440);

        EditText in = a.findViewById(R.id.search_input);
        in.requestFocus();
        ShadowLooper.idleMainLooper();
        // type it a letter at a time, as the keyboard does
        String q = System.getProperty("q", "الصلاة");
        String qf = System.getProperty("qfile", "");
        if (!qf.isEmpty()) {
            q = new String(java.nio.file.Files.readAllBytes(new java.io.File(qf).toPath()),
                    java.nio.charset.StandardCharsets.UTF_8).trim();
        }
        for (int k = 1; k <= q.length(); k++) {
            in.setText(q.substring(0, k));
            in.setSelection(k);
            ShadowLooper.idleMainLooper();
        }
        for (int k = 0; k < 3; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(250);
        }

        Bitmap bmp = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "TYPED-" + TAG + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();

        int[] px = new int[bmp.getWidth() * bmp.getHeight()];
        bmp.getPixels(px, 0, bmp.getWidth(), 0, 0, bmp.getWidth(), bmp.getHeight());
        int dark = 0;
        for (int y = 140; y < 380; y++) {
            for (int x = 420; x < 1020; x++) {
                int c = px[y * bmp.getWidth() + x];
                int lum = ((c >> 16 & 0xff) + (c >> 8 & 0xff) + (c & 0xff)) / 3;
                if (lum < 120) dark++;
            }
        }
        System.out.println("TYPED " + TAG + " scrollX=" + in.getScrollX()
                + " w=" + in.getWidth() + " h=" + in.getHeight()
                + " lines=" + (in.getLayout() == null ? -1 : in.getLayout().getLineCount())
                + " lineWidths=" + (in.getLayout() == null ? "-"
                    : in.getLayout().getLineWidth(0) + "/" + (in.getLayout().getLineCount() > 1
                        ? in.getLayout().getLineWidth(1) : 0f))
                + " boxTop=" + in.getTop() + " boxBottom=" + in.getBottom()
                + " darkPixelsInField=" + dark);
    }
}
