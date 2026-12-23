package shot;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

/** Search results: is the field still there once the list has been scrolled? */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SearchPinShots extends ReviewShots {

    private ListView findList(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView l = findList(g.getChildAt(i));
                if (l != null) return l;
            }
        }
        return null;
    }

    @Test
    public void go() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        i.putExtra(SearchActivity.EXTRA_QUERY, "الصلاة");
        SearchActivity a = launch(SearchActivity.class, i, ThemeManager.LIGHT);
        // let the worker thread return and the adapter fill
        for (int k = 0; k < 6; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(350);
        }
        ShadowLooper.idleMainLooper();
        write(a, "SRCH-top", 0);

        ListView list = findList(a.getWindow().getDecorView());
        if (list == null) {
            System.out.println("SEARCH SHOT: no ListView found");
            return;
        }
        System.out.println("SEARCH LIST: count=" + list.getCount());
        list.setSelection(6);
        ShadowLooper.idleMainLooper();
        write(a, "SRCH-scrolled", 0);
    }
}
