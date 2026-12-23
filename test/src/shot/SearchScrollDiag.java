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

/** Does the results list actually move? Numbers first, then a screenshot at the end of the list. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
public class SearchScrollDiag extends ReviewShots {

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

    private void layout(View root) {
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
    }

    @Test
    public void go() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), SearchActivity.class);
        i.putExtra(SearchActivity.EXTRA_QUERY, "الصلاة");
        SearchActivity a = launch(SearchActivity.class, i, ThemeManager.LIGHT);
        for (int k = 0; k < 6; k++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(300);
        }
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        layout(root);
        ListView list = findList(root);
        if (list == null) { System.out.println("DIAG: no list"); return; }

        android.widget.EditText in = a.findViewById(com.elaraby.hadith.R.id.search_input);
        if (in != null) {
            System.out.println("DIAG field: w=" + in.getWidth() + " h=" + in.getHeight()
                    + " text=[" + in.getText() + "] len=" + in.getText().length()
                    + " padStart=" + in.getPaddingStart() + " padEnd=" + in.getPaddingEnd()
                    + " ellipsize=" + in.getEllipsize()
                    + " layoutDir=" + in.getLayoutDirection()
                    + " textDir=" + in.getTextDirection());
            System.out.println("DIAG field scrollX=" + in.getScrollX()
                    + " lineWidth=" + (in.getLayout() == null ? -1 : in.getLayout().getLineWidth(0))
                    + " lines=" + (in.getLayout() == null ? -1 : in.getLayout().getLineCount())
                    + " totalPadR=" + in.getTotalPaddingRight()
                    + " totalPadL=" + in.getTotalPaddingLeft()
                    + " gravity=" + in.getGravity()
                    + " textScaleX=" + in.getTextScaleX()
                    + " textSizePx=" + in.getTextSize());
            System.out.println("DIAG sel=" + in.getSelectionStart() + ".." + in.getSelectionEnd()
                    + " focus=" + in.hasFocus()
                    + " textColor=" + Integer.toHexString(in.getCurrentTextColor()));
            System.out.println("DIAG field parent: " + in.getParent().getClass().getSimpleName()
                    + " w=" + ((View) in.getParent()).getWidth()
                    + " siblings=" + ((ViewGroup) in.getParent()).getChildCount());
        }
        System.out.println("DIAG count=" + list.getCount()
                + " height=" + list.getHeight()
                + " children=" + list.getChildCount()
                + " first=" + list.getFirstVisiblePosition()
                + " canScrollDown=" + list.canScrollVertically(1));

        // the ancestor chain decides whether the list can ever own the gesture
        View p = list;
        StringBuilder chain = new StringBuilder();
        while (p != null) {
            chain.append(p.getClass().getSimpleName()).append("(").append(p.getHeight()).append(") <- ");
            p = (p.getParent() instanceof View) ? (View) p.getParent() : null;
        }
        System.out.println("DIAG chain: " + chain);

        int guard = 0;
        while (list.canScrollVertically(1) && guard++ < 400) {
            list.scrollListBy(600);
            ShadowLooper.idleMainLooper();
            layout(root);
        }
        System.out.println("DIAG scrolled to first=" + list.getFirstVisiblePosition()
                + " last=" + list.getLastVisiblePosition() + " of " + list.getCount()
                + " steps=" + guard);
        write(a, "SRCH-end", 0);
    }
}
