package shot;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.TasbihActivity;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
public class TapTest {

    @Test
    public void twentyTapsStayOnThePage() {
        TasbihActivity a = Robolectric.buildActivity(TasbihActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);

        View tap = null;
        java.util.ArrayList<View> stack = new java.util.ArrayList<>();
        stack.add(root);
        while (!stack.isEmpty()) {
            View v = stack.remove(0);
            if (v instanceof TextView && "تسبيح".contentEquals(((TextView) v).getText())) {
                View p = v;
                while (p != null && !p.isClickable()) p = (View) p.getParent();
                if (p != null) { tap = p; break; }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) stack.add(g.getChildAt(i));
            }
        }
        System.out.println("DIAG button found=" + (tap != null));
        if (tap == null) throw new AssertionError("tasbih button not found");

        for (int i = 0; i < 20; i++) {
            tap.performClick();
            ShadowLooper.idleMainLooper();
            if (a.isFinishing()) throw new AssertionError("activity finished after tap " + (i + 1));
        }
        System.out.println("DIAG finishing=" + a.isFinishing() + " destroyed=" + a.isDestroyed());
        com.elaraby.hadith.tasbih.TasbihStore st = new com.elaraby.hadith.tasbih.TasbihStore(a);
        System.out.println("DIAG count=" + st.count() + " target=" + st.target());
        if (st.count() != 20) throw new AssertionError("count is " + st.count() + " after 20 taps");
        if (a.isFinishing()) throw new AssertionError("activity finished");
        System.out.println("DIAG twenty taps ok");
    }
}
