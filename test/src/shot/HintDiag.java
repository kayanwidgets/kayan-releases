package shot;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.SearchActivity;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HintDiag {
    private void walk(View v, int depth) {
        String pad = "                                        ".substring(0, Math.min(depth * 2, 36));
        String info = v.getClass().getSimpleName() + " L=" + v.getLeft() + " R=" + v.getRight()
                + " W=" + v.getWidth() + " padL=" + v.getPaddingLeft() + " padR=" + v.getPaddingRight()
                + " dir=" + v.getLayoutDirection();
        if (v instanceof TextView) info += " text='" + ((TextView) v).getText() + "'";
        System.out.println(pad + info);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), depth + 1);
        }
    }

    @Test
    public void dump() {
        SearchActivity a = Robolectric.buildActivity(SearchActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2340);
        walk(root, 0);
    }
}
