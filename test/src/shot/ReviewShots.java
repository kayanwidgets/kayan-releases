package shot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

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
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Full-app review pass: every screen, one width per subclass, bold at 130%,
 * light and dark. Output names start with the width tag so the montage can
 * line them up.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public abstract class ReviewShots {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private int W = 1080, H = 2340;
    private final List<String> log = new ArrayList<>();

    private void metrics(Activity a) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        W = dm.widthPixels;
        H = dm.heightPixels;
    }

    private void fontScale(float scale) {
        android.content.res.Resources r = RuntimeEnvironment.getApplication().getResources();
        DisplayMetrics dm = r.getDisplayMetrics();
        android.content.res.Configuration cfg = r.getConfiguration();
        cfg.fontScale = scale;
        r.updateConfiguration(cfg, dm);
        dm.scaledDensity = dm.density * scale;
    }

    private void boldAll(View v) {
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            t.setTypeface(Typeface.create(t.getTypeface(), Typeface.BOLD));
            t.setTextScaleX(1.08f);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) boldAll(g.getChildAt(i));
        }
    }

    private ScrollView findScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    protected void write(Activity a, String name, int scrollY) throws Exception {
        View root = a.getWindow().getDecorView();
        boldAll(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        ScrollView sv = findScroll(root);
        if (sv != null && scrollY >= 0) {
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            sv.scrollTo(0, scrollY == Integer.MAX_VALUE ? max : Math.min(scrollY, max));
            root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, W, H);
        }
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File(OUT);
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        log.add(name);
    }

    private void shot(Activity a, String name) throws Exception {
        write(a, name, -1);
    }

    protected void shotBottom(Activity a, String name) throws Exception {
        write(a, name, Integer.MAX_VALUE);
    }

    protected <T extends Activity> T launch(Class<T> cls, Intent intent, String mode) {
        ThemeManager.setMode(RuntimeEnvironment.getApplication(), mode);
        ActivityController<T> ctrl = intent == null
                ? Robolectric.buildActivity(cls)
                : Robolectric.buildActivity(cls, intent);
        ctrl.setup();
        T a = ctrl.get();
        ShadowLooper.idleMainLooper();
        return a;
    }

    private void search(SearchActivity a, String q) {
        EditText et = a.findViewById(com.elaraby.hadith.R.id.search_input);
        et.setText(q);
        ShadowLooper.idleMainLooper(800, java.util.concurrent.TimeUnit.MILLISECONDS);
        try { Thread.sleep(900); } catch (InterruptedException ignored) { }
        ShadowLooper.idleMainLooper();
    }

    protected void runAll(String tag) throws Exception {
        fontScale(Float.parseFloat(System.getProperty("shots.fontScale", "1.3")));
        Context app = RuntimeEnvironment.getApplication();

        ThemeManager.setMode(app, ThemeManager.LIGHT);
        ActivityController<SplashActivity> sp = Robolectric.buildActivity(SplashActivity.class).setup();
        metrics(sp.get());
        shot(sp.get(), "R" + tag + "-splash-L");
        ThemeManager.setMode(app, ThemeManager.DARK);
        ActivityController<SplashActivity> spd = Robolectric.buildActivity(SplashActivity.class).setup();
        shot(spd.get(), "R" + tag + "-splash-D");

        MainActivity hl = launch(MainActivity.class, null, ThemeManager.LIGHT);
        shot(hl, "R" + tag + "-home-L");
        shotBottom(launch(MainActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-home-L-bottom");
        MainActivity hd = launch(MainActivity.class, null, ThemeManager.DARK);
        shot(hd, "R" + tag + "-home-D");
        shotBottom(launch(MainActivity.class, null, ThemeManager.DARK), "R" + tag + "-home-D-bottom");

        Intent b = new Intent(app, BooksActivity.class);
        b.putExtra(BooksActivity.EXTRA_COLL, "bukhari");
        shot(launch(BooksActivity.class, b, ThemeManager.LIGHT), "R" + tag + "-books-L");
        shot(launch(BooksActivity.class, b, ThemeManager.DARK), "R" + tag + "-books-D");
        Intent bm = new Intent(app, BooksActivity.class);
        bm.putExtra(BooksActivity.EXTRA_COLL, "muslim");
        shot(launch(BooksActivity.class, bm, ThemeManager.LIGHT), "R" + tag + "-books-muslim-L");

        Intent ch = new Intent(app, ChaptersActivity.class);
        ch.putExtra(ChaptersActivity.EXTRA_COLL, "bukhari");
        ch.putExtra(ChaptersActivity.EXTRA_KITAB, 1);
        ch.putExtra(ChaptersActivity.EXTRA_TITLE, "بدء الوحي");
        shot(launch(ChaptersActivity.class, ch, ThemeManager.LIGHT), "R" + tag + "-chapters-L");
        shot(launch(ChaptersActivity.class, ch, ThemeManager.DARK), "R" + tag + "-chapters-D");

        Intent li = new Intent(app, HadithListActivity.class);
        li.putExtra(HadithListActivity.EXTRA_COLL, "bukhari");
        li.putExtra(HadithListActivity.EXTRA_KITAB, 1);
        li.putExtra(HadithListActivity.EXTRA_BAB, 0);
        li.putExtra(HadithListActivity.EXTRA_TITLE, "بدء الوحي");
        shot(launch(HadithListActivity.class, li, ThemeManager.LIGHT), "R" + tag + "-list-L");
        shot(launch(HadithListActivity.class, li, ThemeManager.DARK), "R" + tag + "-list-D");

        Intent d = new Intent(app, HadithDetailActivity.class);
        d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:1");
        shot(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "R" + tag + "-detail-L");
        shot(launch(HadithDetailActivity.class, d, ThemeManager.DARK), "R" + tag + "-detail-D");
        // a hadith whose text is spliced with the vowelized matn (Dar al-Ta'sil)
        Intent tk = new Intent(app, HadithDetailActivity.class);
        tk.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:15");
        shot(launch(HadithDetailActivity.class, tk, ThemeManager.LIGHT), "R" + tag + "-detail-tashkeel-L");
        shot(launch(HadithDetailActivity.class, tk, ThemeManager.DARK), "R" + tag + "-detail-tashkeel-D");
        shotBottom(launch(HadithDetailActivity.class, tk, ThemeManager.LIGHT), "R" + tag + "-detail-tashkeel-L-bottom");
        write(launch(HadithDetailActivity.class, tk, ThemeManager.LIGHT), "R" + tag + "-detail-tashkeel-L-mid", 1150);
        write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "R" + tag + "-detail-L-mid", 1250);
        write(launch(HadithDetailActivity.class, d, ThemeManager.DARK), "R" + tag + "-detail-D-mid", 1250);
        Intent blk = new Intent(app, HadithDetailActivity.class);
        blk.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:326");
        write(launch(HadithDetailActivity.class, blk, ThemeManager.LIGHT), "R" + tag + "-detail-block-L-mid", 300);
        write(launch(HadithDetailActivity.class, blk, ThemeManager.DARK), "R" + tag + "-detail-block-D-mid", 300);
        shot(launch(HadithDetailActivity.class, blk, ThemeManager.LIGHT), "R" + tag + "-detail-block-L-top");
        Intent longm = new Intent(app, HadithDetailActivity.class);
        longm.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:3");
        shot(launch(HadithDetailActivity.class, longm, ThemeManager.LIGHT), "R" + tag + "-detail-long-L-top");
        Intent rich = new Intent(app, HadithDetailActivity.class);
        rich.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:3902");        shot(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "R" + tag + "-detail-rich-L");
        shot(launch(HadithDetailActivity.class, rich, ThemeManager.DARK), "R" + tag + "-detail-rich-D");
        shotBottom(launch(HadithDetailActivity.class, rich, ThemeManager.LIGHT), "R" + tag + "-detail-rich-L-bottom");

        SearchActivity se = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        shot(se, "R" + tag + "-search-empty-L");
        SearchActivity sr = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(sr, "الرحمة");
        shot(sr, "R" + tag + "-search-results-L");
        SearchActivity srd = launch(SearchActivity.class, null, ThemeManager.DARK);
        search(srd, "الرحمة");
        shot(srd, "R" + tag + "-search-results-D");
        SearchActivity sn = launch(SearchActivity.class, null, ThemeManager.LIGHT);
        search(sn, "ززززز");
        shot(sn, "R" + tag + "-search-none-L");

        HadithRepository repo = HadithRepository.get(app);
        repo.setFavourite("bukhari:1", "bukhari", true);
        repo.setFavourite("muslim:95", "muslim", true);
        shot(launch(FavouritesActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-fav-L");
        shot(launch(FavouritesActivity.class, null, ThemeManager.DARK), "R" + tag + "-fav-D");

        shot(launch(SettingsActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-settings-L");
        shot(launch(SettingsActivity.class, null, ThemeManager.DARK), "R" + tag + "-settings-D");
        shotBottom(launch(SettingsActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-settings-L-bottom");

        shot(launch(WirdActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-wird-L");
        shot(launch(WirdActivity.class, null, ThemeManager.DARK), "R" + tag + "-wird-D");
        shot(launch(TopicsActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-topics-L");
        shot(launch(TopicsActivity.class, null, ThemeManager.DARK), "R" + tag + "-topics-D");
        shot(launch(TasbihActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-tasbih-L");
        shot(launch(TasbihActivity.class, null, ThemeManager.DARK), "R" + tag + "-tasbih-D");
        shot(launch(DhikrPickerActivity.class, null, ThemeManager.LIGHT), "R" + tag + "-dhikr-L");
        shot(launch(DhikrPickerActivity.class, null, ThemeManager.DARK), "R" + tag + "-dhikr-D");

        System.out.println("REVIEW " + tag + " " + W + "x" + H + " " + log.size() + " shots");
    }

    @Config(sdk = 33, qualifiers = "ar-rEG-w320dp-h832dp-450dpi")
    public static class W320 extends ReviewShots {
        @Test public void go() throws Exception { runAll("320"); }
    }

    @Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h832dp-450dpi")
    public static class W360 extends ReviewShots {
        @Test public void go() throws Exception { runAll("360"); }
    }

    @Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
    public static class W393 extends ReviewShots {
        @Test public void go() throws Exception { runAll("393"); }
    }

    /** سبب الورود: a hadith with an occasion, walked down the page. */
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class Asbab extends ReviewShots {
        @Test public void go() throws Exception {
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:6677");
            for (int off : new int[]{2400, 3200, 4000}) {
                write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "AB-" + off, off);
            }
            shotBottom(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "AB-bottom");
        }
    }

    /** الشرح الثاني: one hadith with an Umdat al-Qari row, walked down the page. */
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class Sharh2 extends ReviewShots {
        @Test public void go() throws Exception {
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:326");
            for (int off : new int[]{1200, 1800, 2400, 3000}) {
                write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "S2-" + off, off);
            }
            shotBottom(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "S2-bottom");
            Intent e = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            e.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:10");
            for (int off : new int[]{1500, 2200}) {
                write(launch(HadithDetailActivity.class, e, ThemeManager.LIGHT), "S2b-" + off, off);
            }
        }
    }

    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class W412 extends ReviewShots {
        @Test public void go() throws Exception { runAll("412"); }
    }

    /** الشرح الثالث: one hadith with an Irshad al-Sari row, walked down the page. */
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class Sharh3 extends ReviewShots {
        @Test public void go() throws Exception {
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:6089");
            for (int off : new int[]{700, 1000, 1300, 1600, 1900}) {
                write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "S3-" + off, off);
            }
            shotBottom(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "S3-bottom");
        }
    }

    /** الشرح من رواية أخرى: a hadith whose sharh comes from an identical matn elsewhere. */
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class Shared extends ReviewShots {
        @Test public void go() throws Exception {
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:295");
            for (int off : new int[]{1600, 2000, 2400}) {
                write(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "SH-" + off, off);
            }
        }
    }

    /** الشرح الرابع والخامس: ابن بطال على البخاري، وعياض على مسلم. */
    @Config(sdk = 33, qualifiers = "ar-rEG-w412dp-h892dp-450dpi")
    public static class TwoMore extends ReviewShots {
        @Test public void go() throws Exception {
            Intent d = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            d.putExtra(HadithDetailActivity.EXTRA_ID, "bukhari:2791");
            shotBottom(launch(HadithDetailActivity.class, d, ThemeManager.LIGHT), "S4-bottom");
            Intent e = new Intent(RuntimeEnvironment.getApplication(), HadithDetailActivity.class);
            e.putExtra(HadithDetailActivity.EXTRA_ID, "muslim:6.36");
            shotBottom(launch(HadithDetailActivity.class, e, ThemeManager.LIGHT), "S5-bottom");
        }
    }
}
