package shot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowToast;
import org.robolectric.shadows.ShadowLooper;

import com.elaraby.hadith.BooksActivity;
import com.elaraby.hadith.ChaptersActivity;
import com.elaraby.hadith.DhikrPickerActivity;
import com.elaraby.hadith.FavouritesActivity;
import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.HadithListActivity;
import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.SettingsActivity;
import com.elaraby.hadith.SplashActivity;
import com.elaraby.hadith.TasbihActivity;
import com.elaraby.hadith.TopicsActivity;
import com.elaraby.hadith.WirdActivity;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Functional audit: opens every screen, clicks every clickable thing on it, and
 * reports what happened. Prints one AUDIT line per click so the list can be read
 * straight from the run output.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h851dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Audit {

    private int W = 1080, H = 2340;

    private void idle() {
        ShadowLooper.idleMainLooper();
    }

    private void layout(Activity a) {
        View root = a.getWindow().getDecorView();
        android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
        W = dm.widthPixels;
        H = dm.heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
    }

    private String firstText(View v) {
        if (v instanceof TextView) {
            String t = String.valueOf(((TextView) v).getText()).replace('\n', ' ').trim();
            if (!t.isEmpty()) return t;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String t = firstText(g.getChildAt(i));
                if (!t.isEmpty()) return t;
            }
        }
        return "";
    }

    private String label(View v) {
        StringBuilder sb = new StringBuilder(v.getClass().getSimpleName());
        try {
            if (v.getId() != View.NO_ID) {
                sb.append('#').append(v.getResources().getResourceEntryName(v.getId()));
            }
        } catch (Exception ignored) {
        }
        String t = firstText(v);
        if (t.length() > 42) t = t.substring(0, 42) + "…";
        if (!t.isEmpty()) sb.append(" \"").append(t).append('"');
        return sb.toString();
    }

    private void collect(View v, List<View> out) {
        if (v.getVisibility() == View.VISIBLE && v.isClickable()) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private <T extends Activity> T launch(Class<T> cls, Intent intent) {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), ThemeManager.LIGHT);
        ActivityController<T> c = intent == null
                ? Robolectric.buildActivity(cls)
                : Robolectric.buildActivity(cls, intent);
        c.setup();
        T a = c.get();
        idle();
        layout(a);
        return a;
    }

    private void clickAll(String screen, Class<? extends Activity> cls, Intent intent) {
        Activity a = launch(cls, intent);
        List<View> targets = new ArrayList<>();
        collect(a.getWindow().getDecorView(), targets);
        System.out.println("AUDIT SCREEN " + screen + " clickables=" + targets.size());
        for (int i = 0; i < targets.size(); i++) {
            if (a.isFinishing() || a.isDestroyed()) {
                a = launch(cls, intent);
                targets = new ArrayList<>();
                collect(a.getWindow().getDecorView(), targets);
                if (i >= targets.size()) break;
            }
            View v = targets.get(i);
            String lb = label(v);
            String result = "none";
            try {
                ShadowActivity sa = Shadows.shadowOf(a);
                ShadowToast.reset();
                v.performClick();
                idle();
                StringBuilder acts = new StringBuilder();
                Intent started = sa.getNextStartedActivity();
                if (started != null) {
                    acts.append("started=").append(started.getComponent() == null
                            ? String.valueOf(started.getAction())
                            : started.getComponent().getShortClassName());
                }
                AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
                if (d != null && d.isShowing()) acts.append(acts.length() > 0 ? "," : "").append("dialog");
                String toast = ShadowToast.getTextOfLatestToast();
                if (toast != null && !toast.isEmpty()) acts.append(acts.length() > 0 ? "," : "").append("toast");
                if (a.isFinishing() || a.isDestroyed()) acts.append(acts.length() > 0 ? "," : "").append("finished");
                result = acts.length() == 0 ? "none" : acts.toString();
            } catch (Throwable t) {
                result = "EXC " + t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
                if (result.length() > 160) result = result.substring(0, 160);
            }
            System.out.println("AUDIT " + screen + " | " + lb + " | " + result);
        }
    }

    @Test
    public void everyButton() throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        Context app = RuntimeEnvironment.getApplication();

        clickAll("splash", SplashActivity.class, null);
        clickAll("home", MainActivity.class, null);

        Intent b = new Intent(app, BooksActivity.class);
        b.putExtra(BooksActivity.EXTRA_COLL, "bukhari");
        clickAll("books", BooksActivity.class, b);

        Intent ch = new Intent(app, ChaptersActivity.class);
        ch.putExtra(ChaptersActivity.EXTRA_COLL, "bukhari");
        ch.putExtra(ChaptersActivity.EXTRA_KITAB, 1);
        ch.putExtra(ChaptersActivity.EXTRA_TITLE, "بدء الوحي");
        clickAll("chapters", ChaptersActivity.class, ch);

        Intent li = new Intent(app, HadithListActivity.class);
        li.putExtra(HadithListActivity.EXTRA_COLL, "bukhari");
        li.putExtra(HadithListActivity.EXTRA_KITAB, 1);
        li.putExtra(HadithListActivity.EXTRA_BAB, 0);
        li.putExtra(HadithListActivity.EXTRA_TITLE, "بدء الوحي");
        clickAll("list", HadithListActivity.class, li);

        Intent d = new Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:1");
        clickAll("detail", HadithDetailActivity.class, d);

        clickAll("search", SearchActivity.class, null);
        clickAll("topics", TopicsActivity.class, null);
        clickAll("favourites", FavouritesActivity.class, null);
        clickAll("settings", SettingsActivity.class, null);
        clickAll("tasbih", TasbihActivity.class, null);
        clickAll("dhikr", DhikrPickerActivity.class, null);
        clickAll("wird", WirdActivity.class, null);
    }

    @Test
    public void backFromEveryScreen() {
        Context app = RuntimeEnvironment.getApplication();
        Class<?>[] classes = {MainActivity.class, SearchActivity.class, TopicsActivity.class,
                FavouritesActivity.class, SettingsActivity.class, TasbihActivity.class,
                DhikrPickerActivity.class, WirdActivity.class};
        for (Class<?> c : classes) {
            try {
                Activity a = launch((Class<Activity>) c, null);
                a.onBackPressed();
                idle();
                System.out.println("BACK " + c.getSimpleName() + " ok finishing=" + a.isFinishing());
            } catch (Throwable t) {
                System.out.println("BACK " + c.getSimpleName() + " EXC " + t);
            }
        }
    }

    @Test
    public void speed() {
        Context app = RuntimeEnvironment.getApplication();
        long t0 = System.nanoTime();
        HadithRepository r = HadithRepository.get(app);
        List<HadithRepository.Hit> warm = r.search("الصلاة", null, 40, 0);
        long t1 = System.nanoTime();
        System.out.println("SPEED firstSearch=" + ((t1 - t0) / 1000000) + "ms hits=" + warm.size());

        long t2 = System.nanoTime();
        List<HadithRepository.Hit> s2 = r.search("الصلاة", null, 40, 0);
        long t3 = System.nanoTime();
        System.out.println("SPEED secondSearch=" + ((t3 - t2) / 1000000) + "ms hits=" + s2.size());

        long t4 = System.nanoTime();
        int n = r.countMatches("الصلاة", null);
        long t5 = System.nanoTime();
        System.out.println("SPEED countMatches=" + ((t5 - t4) / 1000000) + "ms n=" + n);

        long t6 = System.nanoTime();
        Hadith h = r.get("bukhari:1");
        long t7 = System.nanoTime();
        System.out.println("SPEED get=" + ((t7 - t6) / 1000000) + "ms id=" + (h == null ? "null" : h.id));

        long t8 = System.nanoTime();
        r.kitabs("bukhari");
        long t9 = System.nanoTime();
        System.out.println("SPEED kitabs=" + ((t9 - t8) / 1000000) + "ms");

        long t10 = System.nanoTime();
        launch(MainActivity.class, null);
        long t11 = System.nanoTime();
        System.out.println("SPEED homeOpen=" + ((t11 - t10) / 1000000) + "ms");

        long t12 = System.nanoTime();
        Intent d = new Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:3902");
        launch(HadithDetailActivity.class, d);
        long t13 = System.nanoTime();
        System.out.println("SPEED detailOpen=" + ((t13 - t12) / 1000000) + "ms");
    }
}
