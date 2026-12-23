package com.elaraby.hadith;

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
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.ui.Ui;
import com.elaraby.hadith.ui.BaseActivity;


/**
 * مكتبة الأذكار — his new library screen: the night arch at the top, the title under it, the
 * search field, the six tiles in his checkerboard of purple and cream, then أذكار اليوم and the
 * mosque band along the foot.
 *
 * Every picture here is cut from the sheets and the design he sent. Nothing is drawn by hand:
 * the tiles carry his illustrations, the arch is his own night scene with the cream outside it
 * keyed to transparency, and the band is his panorama from the second screen of his drawing.
 */
public class AdhkarActivity extends BaseActivity {

    private static final String[] TILE_LABELS = {
            "أذكار المساء", "أذكار الصباح", "أذكار النوم",
            "أذكار بعد الصلاة", "أذكار الدعاء", "أذكار متنوعة"};

    private static final int[] TILE_ART = {
            R.drawable.adhkar_tile_moon, R.drawable.adhkar_tile_sun, R.drawable.adhkar_tile_bed,
            R.drawable.adhkar_tile_mosque, R.drawable.adhkar_tile_hands,
            R.drawable.adhkar_tile_beads};

    /** his checkerboard: purple, cream / cream, purple / purple, cream */
    private static final boolean[] TILE_PURPLE = {true, false, false, true, true, false};

    /** the book keeps one chapter for morning and evening together: 27 */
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
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout page = Ui.column(this);
        page.addView(header());

        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 2, 16, 0);
        body.addView(searchField());
        Ui.spacer(this, 16);
        body.addView(grid());
        Ui.spacer(this, 14);
        body.addView(todayStrip());
        Ui.spacer(this, 6);
        page.addView(body);

        page.addView(Ui.domeBand(this, R.drawable.adhkar_band_new, 92));
        scroll.addView(page);
        return scroll;
    }

    /** his arch, his title, and the line under it */
    private View header() {
        LinearLayout head = Ui.column(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView arch = new ImageView(this);
        arch.setImageResource(R.drawable.adhkar_arch_header);
        arch.setScaleType(ImageView.ScaleType.FIT_XY);
        arch.setAdjustViewBounds(false);
        int w = getResources().getDisplayMetrics().widthPixels;
        head.addView(arch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(w * 315f / 523f)));

        TextView title = Ui.text(this, "مكتبة الأذكار", 30, R.color.header_title, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        Ui.margin(title, this, 0, 6, 0, 0);
        head.addView(title);

        TextView sub = Ui.text(this, "كن دائم الذكر.. واطمن قلبك", 15, R.color.brand_light, false);
        sub.setTypeface(Ui.naskh(this));
        sub.setGravity(Gravity.CENTER);
        Ui.margin(sub, this, 0, 2, 0, 6);
        head.addView(sub);
        return head;
    }

    /** his white rounded field, the glass on the right in Arabic */
    private View searchField() {
        LinearLayout field = Ui.row(this);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(Ui.stroked(this, R.color.surface, 26, R.color.gold_edge, 1));
        Ui.pad(field, this, 16, 13, 16, 13);

        ImageView glass = Ui.icon(this, R.drawable.i3_search, 21);
        field.addView(glass);

        TextView hint = Ui.text(this, "ابحث عن ذكر ...", 15, R.color.text_muted, false);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hp.setMarginStart(Ui.dp(this, 10));
        field.addView(hint, hp);

        field.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarChaptersActivity.class);
            i.putExtra(AdhkarChaptersActivity.EXTRA_SEARCH, true);
            startActivity(i);
        });
        return field;
    }

    /** two columns of three, in the order his drawing has them */
    private View grid() {
        LinearLayout grid = Ui.column(this);
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER);
            for (int c = 0; c < 2; c++) {
                final int which = r * 2 + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, Ui.dp(this, 104), 1f);
                int gap = Ui.dp(this, 6);
                lp.setMargins(gap, gap, gap, gap);
                row.addView(tile(which), lp);
            }
            grid.addView(row);
        }
        return grid;
    }

    private View tile(final int which) {
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER);
        if (TILE_PURPLE[which]) {
            tile.setBackground(Ui.gradient(this, R.color.brand, R.color.brand_light, 18, true));
        } else {
            tile.setBackground(Ui.stroked(this, R.color.surface, 18, R.color.gold_edge, 1));
        }
        Ui.pad(tile, this, 8, 8, 8, 8);

        ImageView art = new ImageView(this);
        art.setImageResource(TILE_ART[which]);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tile.addView(art, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView label = Ui.text(this, TILE_LABELS[which], 14,
                TILE_PURPLE[which] ? R.color.on_brand : R.color.brand, true);
        label.setGravity(Gravity.CENTER);
        label.setTypeface(Ui.naskh(this));
        Ui.margin(label, this, 0, 2, 0, 2);
        tile.addView(label);

        tile.setOnClickListener(v -> open(which));
        return tile;
    }

    private void open(int which) {
        switch (which) {
            case 0: chapter(CH_SABAH_MASAA, "أذكار المساء"); break;
            case 1: chapter(CH_SABAH_MASAA, "أذكار الصباح"); break;
            case 2: chapter(CH_SLEEP, "أذكار النوم"); break;
            case 3: chapter(CH_AFTER_PRAYER, "أذكار بعد الصلاة"); break;
            case 4: list(true); break;
            default: list(false); break;
        }
    }

    private void chapter(int num, String title) {
        Adhkar.Chapter ch = Adhkar.chapter(num);
        if (ch == null || ch.items.isEmpty()) return;
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, num);
        i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, title);
        startActivity(i);
    }

    /** his دعاء tile narrows the chapter list to the book's supplication chapters */
    private void list(boolean duasOnly) {
        Intent i = new Intent(this, AdhkarChaptersActivity.class);
        i.putExtra(AdhkarChaptersActivity.EXTRA_DUAS, duasOnly);
        startActivity(i);
    }

    /** أذكار اليوم: his strip, with the arrows moving through the day's sections */
    private View todayStrip() {
        LinearLayout strip = Ui.row(this);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBackground(Ui.stroked(this, R.color.surface, 20, R.color.gold_edge, 1));
        Ui.pad(strip, this, 10, 8, 10, 8);

        ImageView prev = arrow(R.drawable.ic_back);
        prev.setOnClickListener(v -> cycle(-1));
        strip.addView(prev);

        LinearLayout words = Ui.column(this);
        words.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, "أذكار اليوم", 15, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        words.addView(t);
        TextView s = Ui.text(this, subtitle(), 11.5f, R.color.text_muted, false);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.CENTER);
        words.addView(s);
        strip.addView(words, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView next = arrow(R.drawable.ic_back);
        next.setRotation(180f);
        next.setOnClickListener(v -> cycle(1));
        strip.addView(next);

        strip.setOnClickListener(v -> open(today));
        return strip;
    }

    private String subtitle() {
        return "معنا نعيش مع ذكر الله · " + TILE_LABELS[today];
    }

    private void cycle(int step) {
        today = (today + step + TILE_LABELS.length) % TILE_LABELS.length;
        setScreen(build(), false);
    }

    private ImageView arrow(int icon) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        iv.setBackground(Ui.round(this, R.color.brand, 999));
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        return iv;
    }
}
