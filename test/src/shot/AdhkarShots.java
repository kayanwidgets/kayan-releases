package shot;

import android.content.Intent;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * لقطات قائمة الأذكار في الوضعين: المساء بصيغته المطبوعة، وكارت العدد «عشر مرات».
 */
@RunWith(org.robolectric.RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h780dp-xhdpi")
public class AdhkarShots extends ReviewShots {

    private Intent forList(String which, String id) {
        Intent i = new Intent();
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_FILTER, which);
        if (id != null) i.putExtra(AdhkarChapterActivity.EXTRA_ID, id);
        return i;
    }

    @Test
    public void go() throws Exception {
        write(launch(AdhkarChapterActivity.class, forList("evening", "dhikr-081"), ThemeManager.LIGHT),
                "EV-evening-081-L", 0);
        write(launch(AdhkarChapterActivity.class, forList("morning", "dhikr-081"), ThemeManager.LIGHT),
                "EV-morning-081-L", 0);
        write(launch(AdhkarChapterActivity.class, forList("morning", "dhikr-096"), ThemeManager.LIGHT),
                "EV-count096-L", 0);
        write(launch(AdhkarChapterActivity.class, forList("evening", "dhikr-081"), ThemeManager.DARK),
                "EV-evening-081-D", 0);
    }
}
