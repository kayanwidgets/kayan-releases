package com.elaraby.hadith;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

/**
 * مكتبة الأذكار — his empty library template is the whole ground of this screen: the arched night
 * header, the cream body, the search frame, the six empty slots, the strip and the five nav
 * circles are all one picture he drew. This class only puts live text and his own illustrations
 * into the boxes he left empty, at the positions measured from his file.
 *
 * Template: 625x1254 as it arrived, screen area inside its frame 569x1217, so it is drawn at about
 * 1.9x on a 1080-wide screen. That is soft, and it is reported as soft rather than sharpened.
 */
public class AdhkarActivity extends BaseActivity {

    // ---- boxes measured from his template, as fractions of the screen area ----
    private static final float[] SEARCH = {0.0680f, 0.3800f, 0.8620f, 0.0500f};
    private static final float[] SLOT_L = {0.0680f, 0f, 0.4100f, 0f};
    private static final float[] SLOT_R = {0.5120f, 0f, 0.4160f, 0f};
    private static final float[][] ROWS = {
            {0.4470f, 0.0980f}, {0.5580f, 0.0980f}, {0.6680f, 0.0980f}};
    private static final float[] STRIP = {0.1280f, 0.7860f, 0.7440f, 0.0700f};
    private static final float[] NAV = {0.03f, 0.8720f, 0.94f, 0.1100f};
    private static final float[] HEAD = {0.10f, 0.2880f, 0.80f, 0.0880f};

    private static final String[] TILE_LABELS = {
            "أذكار المساء", "أذكار الصباح", "أذكار النوم",
            "أذكار بعد الصلاة", "أذكار الدعاء", "أذكار متنوعة"};

    private static final int[] TILE_ART = {
            R.drawable.adhkar_tile_moon, R.drawable.adhkar_tile_sun, R.drawable.adhkar_tile_bed,
            R.drawable.adhkar_tile_mosque, R.drawable.adhkar_tile_hands,
            R.drawable.adhkar_tile_beads};

    private static final int CH_SABAH_MASAA = 27;
    private static final int CH_SLEEP = 28;
    private static final int CH_AFTER_PRAYER = 25;

    private int today = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        if (savedInstanceState != null) today = savedInstanceState.getInt("today", 1);
        setScreen(build(), false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("today", today);
    }

    private View build() {
        Frac frame = new Frac(this);
        frame.setBackgroundColor(Ui.color(this, R.color.bg));

        ImageView ground = new ImageView(this);
        ground.setImageResource(R.drawable.adhkar_library_ground2);
        ground.setScaleType(ImageView.ScaleType.FIT_XY);
        frame.addFull(ground);

        frame.add(headText(), HEAD);
        frame.add(searchHint(), SEARCH);
        for (int i = 0; i < 6; i++) {
            float[] col = (i % 2 == 0) ? SLOT_L : SLOT_R;
            float[] row = ROWS[i / 2];
            frame.add(tile(i), new float[]{col[0], row[0], col[2], row[1]});
        }
        frame.add(todayStrip(), STRIP);
        frame.add(navBar(), NAV);
        return frame;
    }

    /** the empty cream panel his template leaves under the arch is for the title */
    private View headText() {
        LinearLayout head = Ui.column(this);
        head.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, "مكتبة الأذكار", 17, R.color.header_title, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView s = Ui.text(this, "ذكر يريح القلب ويقربك من الله", 10.5f, R.color.brand_light, false);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 2);
        head.addView(s, slp);
        return head;
    }

    /** his search frame, with the placeholder where an Arabic reader starts */
    private View searchHint() {
        TextView hint = Ui.text(this, "ابحث عن ذكر ...", 15, R.color.text_muted, false);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        hint.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 52), 0);
        hint.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarChaptersActivity.class);
            i.putExtra(AdhkarChaptersActivity.EXTRA_SEARCH, true);
            startActivity(i);
        });
        return hint;
    }

    private View tile(final int which) {
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER);

        ImageView art = new ImageView(this);
        art.setImageResource(TILE_ART[which]);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), 0);
        tile.addView(art, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView label = Ui.text(this, TILE_LABELS[which], 13.5f, R.color.brand, true);
        label.setGravity(Gravity.CENTER);
        label.setTypeface(Ui.naskh(this));
        label.setMaxLines(2);
        label.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        tile.addView(label, lp);

        TextView count = countLine(which);
        if (count != null) {
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 1);
            tile.addView(count, clp);
        }

        tile.setOnClickListener(v -> open(which));
        return tile;
    }

    /**
     * The number on a tile is read from the same list the screen opens, never typed in: the two
     * lists of the day-and-night chapter differ, so they are counted separately.
     */
    private TextView countLine(int which) {
        int n = -1;
        if (which == 0) n = Adhkar.chapter(CH_SABAH_MASAA) == null ? -1
                : Adhkar.chapter(CH_SABAH_MASAA).items("evening").size();
        else if (which == 1) n = Adhkar.chapter(CH_SABAH_MASAA) == null ? -1
                : Adhkar.chapter(CH_SABAH_MASAA).items("morning").size();
        else if (which == 2) n = Adhkar.chapter(CH_SLEEP) == null ? -1
                : Adhkar.chapter(CH_SLEEP).items(null).size();
        else if (which == 3) n = Adhkar.chapter(CH_AFTER_PRAYER) == null ? -1
                : Adhkar.chapter(CH_AFTER_PRAYER).items(null).size();
        if (n < 0) return null;
        TextView t = Ui.text(this, com.elaraby.hadith.tasbih.Digits.ar(n) + " ذكرًا",
                10.5f, R.color.brand_light, false);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void open(int which) {
        switch (which) {
            case 0: listOfTheDay("evening", "أذكار المساء"); break;
            case 1: listOfTheDay("morning", "أذكار الصباح"); break;
            case 2: chapter(CH_SLEEP, "أذكار النوم", null); break;
            case 3: chapter(CH_AFTER_PRAYER, "أذكار بعد الصلاة", null); break;
            case 4: list(true); break;
            default: list(false); break;
        }
    }

    /** the tile opens the list of cards, the way his reference draws it, not one card on its own */
    private void listOfTheDay(String filter, String title) {
        Intent i = new Intent(this, AdhkarListActivity.class);
        i.putExtra(AdhkarListActivity.EXTRA_FILTER, filter);
        i.putExtra(AdhkarListActivity.EXTRA_TITLE, title);
        startActivity(i);
    }

    private void chapter(int num, String title, String filter) {
        Adhkar.Chapter ch = Adhkar.chapter(num);
        if (ch == null || ch.items.isEmpty()) return;
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, num);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, title);
        if (filter != null) i.putExtra(AdhkarChapterActivity.EXTRA_FILTER, filter);
        startActivity(i);
    }

    private void list(boolean duasOnly) {
        Intent i = new Intent(this, AdhkarChaptersActivity.class);
        i.putExtra(AdhkarChaptersActivity.EXTRA_DUAS, duasOnly);
        startActivity(i);
    }

    /** أذكار اليوم in his empty strip */
    private View todayStrip() {
        LinearLayout words = Ui.column(this);
        words.setGravity(Gravity.CENTER);
        // the card is drawn here, not left empty: the two lines sit inside its border
        words.setBackground(Ui.stroked(this, R.color.surface, 14, R.color.gold_edge_soft, 1));
        Ui.pad(words, this, 10, 3, 10, 3);
        TextView t = Ui.text(this, "أذكار اليوم", 14, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        words.addView(t);
        TextView s = Ui.text(this, "معنا نعيش مع ذكر الله · " + TILE_LABELS[today], 10.5f,
                R.color.text_muted, false);
        s.setSingleLine(true);
        s.setAutoSizeTextTypeUniformWithConfiguration(8, 10, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.CENTER);
        words.addView(s);
        words.setOnClickListener(v -> open(today));
        return words;
    }

    /**
     * His five circles. The three that have a screen behind them are wired; «عن التطبيق» and
     * «معلومات» are drawn as his design has them and do nothing until he says where they go.
     */
    private View navBar() {
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER);
        // the template's own centre disc would sit under «المفضلة» and read as the active tab.
        // The bar carries its own ground and fills the item for the section the reader is in.
        bar.setBackground(Ui.round(this, R.color.brand_deep, 24));
        Ui.pad(bar, this, 6, 4, 6, 4);
        // drawn left to right; an Arabic reader meets them right to left, so the order here is the
        // reverse of the order he sees: الرئيسية، الأذكار، المفضلة، البحث، الإعدادات — the same five
        // the rest of the app carries, not a second set.
        int[] icons = {R.drawable.i3_settings, R.drawable.i3_search, R.drawable.i3_bookmark,
                R.drawable.i3_misbaha, R.drawable.i3_home};
        String[] names = {"الإعدادات", "البحث", "المفضلة", "الأذكار", "الرئيسية"};
        for (int i = 0; i < 5; i++) {
            final int which = i;
            LinearLayout cell = Ui.column(this);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);

            boolean active = which == 3;   // الأذكار: the section this screen belongs to
            ImageView ic = new ImageView(this);
            ic.setImageResource(icons[i]);
            ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (active) {
                ic.setBackground(Ui.round(this, R.color.brand, 999));
                ic.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
                LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                        Ui.dp(this, 38), Ui.dp(this, 38));
                ap.bottomMargin = Ui.dp(this, 2);
                cell.addView(ic, ap);
            } else {
                cell.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
            }

            TextView tv = Ui.text(this, names[i], 9.5f, R.color.on_brand, false);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setPadding(Ui.dp(this, 1), 0, Ui.dp(this, 1), 0);
            tv.setAutoSizeTextTypeUniformWithConfiguration(7, 10, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
            cell.addView(tv);

            // no cell is lifted: the ground draws its own disc at the centre, and lifting a cell
            // that is not over it clipped the icon against the bar's edge
            cell.setOnClickListener(v -> {
                if (which == 0) openTab(TAB_SETTINGS);
                else if (which == 1) openTab(TAB_SEARCH);
                else if (which == 2) openTab(TAB_FAV);
                else if (which == 4) openTab(TAB_HOME);
            });
            bar.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return bar;
    }

    /**
     * A frame that places children by fractions of its own size, so every box sits where his
     * template draws it whatever the screen measures.
     */
    private static class Frac extends FrameLayout {
        Frac(Context c) { super(c); }

        private final java.util.List<float[]> rects = new java.util.ArrayList<>();

        void addFull(View v) {
            super.addView(v, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        void add(View v, float[] r) {
            rects.add(r);
            super.addView(v);
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
            setMeasuredDimension(w, h);
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (i == 0) {
                    child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
                } else {
                    float[] r = rects.get(i - 1);
                    child.measure(
                            MeasureSpec.makeMeasureSpec(Math.round(r[2] * w), MeasureSpec.EXACTLY),
                            MeasureSpec.makeMeasureSpec(Math.round(r[3] * h), MeasureSpec.EXACTLY));
                }
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l, h = b - t;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (i == 0) {
                    child.layout(0, 0, w, h);
                } else {
                    float[] rc = rects.get(i - 1);
                    int x = Math.round(rc[0] * w), y = Math.round(rc[1] * h);
                    child.layout(x, y, x + child.getMeasuredWidth(),
                            y + child.getMeasuredHeight());
                }
            }
        }
    }
}
