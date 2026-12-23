package shot;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import com.elaraby.hadith.BooksActivity;
import com.elaraby.hadith.ChaptersActivity;
import com.elaraby.hadith.FavouritesActivity;
import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.HadithListActivity;
import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.SearchActivity;
import com.elaraby.hadith.SettingsActivity;
import com.elaraby.hadith.SplashActivity;
import com.elaraby.hadith.TasbihActivity;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w384dp-h832dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Shots {

    private static final int W = Integer.getInteger("shot.w", 1080);
    private static final int H = Integer.getInteger("shot.h", 2340);
    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private final List<String> log = new ArrayList<>();

    private void fontScale(android.content.Context app, float scale) {
        android.content.res.Resources r = app.getResources();
        android.util.DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
        System.out.println("DIAG fontScale=" + r.getConfiguration().fontScale);
    }

    private <T extends Activity> T launch(Class<T> cls, android.content.Intent intent, String mode) {
        ThemeManager.setMode(org.robolectric.RuntimeEnvironment.getApplication(), mode);
        ActivityController<T> ctrl = intent == null
                ? Robolectric.buildActivity(cls)
                : Robolectric.buildActivity(cls, intent);
        ctrl.setup();
        T a = ctrl.get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private void search(com.elaraby.hadith.SearchActivity a, String q) {
        android.widget.EditText et = a.findViewById(com.elaraby.hadith.R.id.search_input);
        System.out.println("DIAG input=" + (et != null) + " len0=" + (et == null ? -1 : et.getText().length()));
        et.setText(q);
        System.out.println("DIAG len1=" + et.getText().length());
        ShadowLooper.idleMainLooper(800, java.util.concurrent.TimeUnit.MILLISECONDS);
        try { Thread.sleep(900); } catch (InterruptedException ignored) { }
        ShadowLooper.idleMainLooper();
        System.out.println("DIAG len2=" + et.getText().length() + " w=" + et.getWidth() + " h=" + et.getHeight() + " color=" + Integer.toHexString(et.getCurrentTextColor()) + " vis=" + et.getVisibility());
    }


    private void tapTasbih(Activity a, int n) {
        View hit = findTappable(a.getWindow().getDecorView());
        System.out.println("DIAG tasbih button=" + (hit != null));
        if (hit == null) return;
        for (int i = 0; i < n; i++) hit.performClick();
        ShadowLooper.idleMainLooper();
        dumpText(a.getWindow().getDecorView(), 0);
    }

    private View findByLabel(View v, String label) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findByLabel(g.getChildAt(i), label);
                if (hit != null) return hit;
            }
        }
        if (v.isClickable() && hasLabel(v, label)) return v;
        return null;
    }

    private View findTappable(View v) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findTappable(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        if (v.isClickable() && hasLabel(v, "تسبيح")) return v;
        return null;
    }

    private boolean hasLabel(View v, String label) {
        if (v instanceof android.widget.TextView
                && label.contentEquals(((android.widget.TextView) v).getText())) return true;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                if (hasLabel(g.getChildAt(i), label)) return true;
        }
        return false;
    }


    private void dumpText(View v, int depth) {
        if (v instanceof android.widget.TextView) {
            android.widget.TextView t = (android.widget.TextView) v;
            System.out.println("DIAG tv text=[" + t.getText() + "] vis=" + t.getVisibility()
                    + " w=" + t.getWidth() + " h=" + t.getHeight() + " y=" + t.getTop()
                    + " color=" + Integer.toHexString(t.getCurrentTextColor())
                    + " size=" + t.getTextSize());
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) dumpText(g.getChildAt(i), depth + 1);
        }
    }

    private android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView s = findScroll(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    private void shotAt(Activity a, String name, int scrollY) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        android.widget.ScrollView sv = findScroll(root);
        if (sv != null) sv.scrollTo(0, scrollY);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        log.add(name);
    }

    private void shot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        java.io.File dir = new java.io.File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new java.io.File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        log.add(name);
    }

    @Test
    public void screenshots() throws Exception {
        String q = System.getProperty("shot.qualifiers");
        if (q != null && !q.isEmpty()) {
            org.robolectric.RuntimeEnvironment.setQualifiers(q);
        }
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();

        int n = HadithRepository.get(app).search("الرحمة", null, 50, 0).size();
        int n2 = HadithRepository.get(app).countMatches("الرحمة", null);
        System.out.println("DIAG search الرحمة hits=" + n + " count=" + n2 + " total=" + HadithRepository.get(app).total());

        // splash has a delayed hand-off; shoot it before the looper runs
        ThemeManager.setMode(app, ThemeManager.LIGHT);
        ActivityController<SplashActivity> sp = Robolectric.buildActivity(SplashActivity.class).setup();
        shot(sp.get(), "01-splash-light");
        ThemeManager.setMode(app, ThemeManager.DARK);
        ActivityController<SplashActivity> spd = Robolectric.buildActivity(SplashActivity.class).setup();
        shot(spd.get(), "02-splash-dark");

        shot(launch(MainActivity.class, null, ThemeManager.LIGHT), "03-home-light");
        shot(launch(MainActivity.class, null, ThemeManager.DARK), "04-home-dark");
        TasbihActivity t1 = launch(TasbihActivity.class, null, ThemeManager.LIGHT);
        tapTasbih(t1, 33);
        shot(t1, "30-tasbih-light");
        com.elaraby.hadith.DhikrPickerActivity dp1 = launch(com.elaraby.hadith.DhikrPickerActivity.class, null, ThemeManager.LIGHT);
        shot(dp1, "32-dhikr-list-light");
        com.elaraby.hadith.DhikrPickerActivity dp2 = launch(com.elaraby.hadith.DhikrPickerActivity.class, null, ThemeManager.DARK);
        shot(dp2, "33-dhikr-list-dark");
        View rec = findByLabel(t1.getWindow().getDecorView(), "سجل التسبيحات");
        System.out.println("DIAG record button=" + (rec != null));
        if (rec != null) {
            rec.performClick();
            ShadowLooper.idleMainLooper();
            android.app.Dialog dlg = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            System.out.println("DIAG record dialog=" + (dlg != null) + " showing=" + (dlg != null && dlg.isShowing()));
            if (dlg != null) dlg.dismiss();
        }
        TasbihActivity t2 = launch(TasbihActivity.class, null, ThemeManager.DARK);
        tapTasbih(t2, 33);
        shot(t2, "31-tasbih-dark");

        com.elaraby.hadith.tasbih.TasbihStore st = new com.elaraby.hadith.tasbih.TasbihStore(app);
        int[] goals = {33, 100, 1000, 10000};
        for (int gi = 0; gi < goals.length; gi++) {
            int g = goals[gi];
            st.setTarget(g);
            st.setCount(g);
            shot(launch(TasbihActivity.class, null, ThemeManager.LIGHT), "40" + gi + "-count-" + g + "-light");
            shot(launch(TasbihActivity.class, null, ThemeManager.DARK), "50" + gi + "-count-" + g + "-dark");
        }
        st.setTarget(1000);
        st.setCount(1017);
        shot(launch(TasbihActivity.class, null, ThemeManager.LIGHT), "60-count-1017-light");
        st.setTarget(33);
        st.setCount(0);

        float[] scales = {1.0f, 1.3f, 1.5f};
        for (int si = 0; si < scales.length; si++) {
            float sc = scales[si];
            fontScale(app, sc);
            st.setTarget(33);
            st.setCount(11);
            shot(launch(TasbihActivity.class, null, ThemeManager.LIGHT), "70" + si + "-scale-" + sc + "-tasbih-light");
            shot(launch(MainActivity.class, null, ThemeManager.LIGHT), "71" + si + "-scale-" + sc + "-home-light");
            shot(launch(com.elaraby.hadith.DhikrPickerActivity.class, null, ThemeManager.LIGHT), "72" + si + "-scale-" + sc + "-dhikr-light");
        }
        fontScale(app, 1.0f);

        SearchActivity s1 = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(s1, "الرحمة");
        shot(s1, "05-results-light");
        SearchActivity s2 = launch(SearchActivity.class, null, ThemeManager.DARK);
        search(s2, "الرحمة");
        shot(s2, "06-results-dark");
        SearchActivity s3 = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(s3, "ززززز");
        shot(s3, "07-empty-light");
        SearchActivity s4 = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(s4, "ابو هريره");
        shot(s4, "07b-narrator-light");
        SearchActivity s5 = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(s5, "1");
        shot(s5, "07c-number-light");

        android.content.Intent d = new android.content.Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:1");
        shot(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "08-detail-light");
        shot(launch(HadithDetailActivity.class, d, ThemeManager.DARK), "09-detail-dark");

        // a hadith that has takhrij, accepted extras and a parallel wording
        android.content.Intent rich = new android.content.Intent();
        rich.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:3902");
        shot(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "08b-detail-rich-light");
        shot(launch(HadithDetailActivity.class, rich, ThemeManager.DARK), "09b-detail-rich-dark");
        shotAt(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "08c-detail-rich-mid", 1500);
        shotAt(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "08d-detail-rich-end", 3400);
        shotAt(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "08e-detail-rich-last", 6200);

        HadithRepository repo = HadithRepository.get(app);
        repo.setFavourite("bukhari:1", "bukhari", true);
        repo.setFavourite("muslim:95", "muslim", true);
        shot(launch(FavouritesActivity.class, null, ThemeManager.LIGHT), "10-favourites-light");
        shot(launch(FavouritesActivity.class, null, ThemeManager.DARK), "11-favourites-dark");

        shot(launch(SettingsActivity.class, null, ThemeManager.LIGHT), "12-settings-light");
        shot(launch(SettingsActivity.class, null, ThemeManager.DARK), "13-settings-dark");

        android.content.Intent b = new android.content.Intent(app, BooksActivity.class);
        b.putExtra(BooksActivity.EXTRA_COLL, "bukhari");
        shot(launch(BooksActivity.class, b, ThemeManager.LIGHT), "14-books-light");
        shot(launch(BooksActivity.class, b, ThemeManager.DARK), "15-books-dark");

        android.content.Intent ch = new android.content.Intent(app, ChaptersActivity.class);
        ch.putExtra(ChaptersActivity.EXTRA_COLL, "bukhari");
        ch.putExtra(ChaptersActivity.EXTRA_KITAB, 1);
        ch.putExtra(ChaptersActivity.EXTRA_TITLE, "بدء الوحي");
        shot(launch(ChaptersActivity.class, ch, ThemeManager.LIGHT), "16-chapters-light");

        android.content.Intent hl = new android.content.Intent(app, HadithListActivity.class);
        hl.putExtra(HadithListActivity.EXTRA_COLL, "bukhari");
        hl.putExtra(HadithListActivity.EXTRA_KITAB, 1);
        hl.putExtra(HadithListActivity.EXTRA_BAB, 0);
        hl.putExtra(HadithListActivity.EXTRA_TITLE, "بدء الوحي");
        shot(launch(HadithListActivity.class, hl, ThemeManager.LIGHT), "17-list-light");
        shot(launch(HadithListActivity.class, hl, ThemeManager.DARK), "18-list-dark");

        System.out.println("SHOTS " + log);
    }
}
