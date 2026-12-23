package com.elaraby.hadith;

import android.content.Intent;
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
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.CircleImage;
import com.elaraby.hadith.ui.Ornaments;
import com.elaraby.hadith.ui.Ui;

/**
 * شاشة الأذكار, to the owner's mockup: the night photo, the arch panel carrying the name, the
 * four filter chips, one card per set with a round photo, and the المفضلة button at the foot.
 * The counts are the dataset's, printed inside his own «( ٢٧ ذكرا )» pill.
 */
public class AdhkarActivity extends BaseActivity {

    private static final String[] CARD_TITLES = {"أذكار الصباح", "أذكار المساء",
            "أذكار متنوعة", "أذكار النوم"};
    private static final String[] CARD_SUBS = {"للبداية الطيبة والنشاط", "للسكينة والطمأنينة",
            "لكل وقت وحين", "لنوم هادئ وراحة كبيرة"};
    private static final int[] CARD_THUMBS = {R.drawable.adhkar_thumb_sunrise,
            R.drawable.adhkar_thumb_mosque, R.drawable.adhkar_thumb_beads,
            R.drawable.adhkar_thumb_bed};

    private int chip = 0;

    @Override
    protected boolean wantsDomeBand() { return true; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        if (savedInstanceState != null) chip = savedInstanceState.getInt("chip", 0);
        setScreen(build(), false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("chip", chip);
    }

    @Override
    protected void onResume() {
        super.onResume();
        setScreen(build(), false);
    }

    private int countFor(int card) {
        if (card == 0 || card == 1) {
            Adhkar.Chapter ch = Adhkar.chapter(27);
            return ch == null ? 0 : ch.dhikrCount();
        }
        if (card == 3) {
            int n = 0;
            for (Adhkar.Chapter ch : Adhkar.chapters()) {
                if (Adhkar.T_SLEEP.equals(Adhkar.themeOf(ch.num))) n += ch.dhikrCount();
            }
            return n;
        }
        Adhkar.Chapter ch = Adhkar.chapter(27);
        return Adhkar.dhikrCount() - (ch == null ? 0 : ch.dhikrCount());
    }

    private View build() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.color(this, R.color.bg));
        LinearLayout page = Ui.column(this);
        page.setPadding(0, 0, 0, 0);

        page.addView(hero());
        page.addView(ruleStrip());

        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 14, 10, 14, 20);
        body.addView(chips());
        Ui.spacer(this, 14);
        for (int i = 0; i < CARD_TITLES.length; i++) {
            if (visible(i)) {
                body.addView(card(i));
                Ui.spacer(this, 12);
            }
        }
        Ui.spacer(this, 4);
        body.addView(favouritesButton());
        page.addView(body);
        scroll.addView(page);
        return scroll;
    }

    private boolean visible(int card) {
        if (chip == 0 || chip == 3) return true;
        return card == chip - 1;
    }

    private View hero() {
        FrameLayout frame = new FrameLayout(this);
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.adhkar_hero);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = Math.round(w * 1030f / 1024f);
        frame.addView(art, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, h));

        frame.addView(floatingIcon(R.drawable.ic_back, 180f, v -> finish()), atTop(false));
        frame.addView(floatingIcon(R.drawable.i3_settings, 0f,
                v -> startActivity(new Intent(this, SettingsActivity.class))), atTop(true));
        return frame;
    }

    private FrameLayout.LayoutParams atTop(boolean end) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        p.gravity = Gravity.TOP | (end ? Gravity.END : Gravity.START);
        p.setMarginStart(Ui.dp(this, 10));
        p.setMarginEnd(Ui.dp(this, 10));
        p.topMargin = Ui.dp(this, 10);
        return p;
    }

    private View floatingIcon(int icon, float rotation, View.OnClickListener click) {
        FrameLayout box = new FrameLayout(this);
        box.setBackground(Ui.round(this, R.color.brand, 999));
        box.setAlpha(0.92f);
        ImageView iv = Ui.icon(this, icon, 20);
        if (rotation != 0f) iv.setRotation(rotation);
        if (icon == R.drawable.ic_back) iv.setColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20));
        ip.gravity = Gravity.CENTER;
        box.addView(iv, ip);
        box.setOnClickListener(click);
        return box;
    }

    private View ruleStrip() {
        View v = new View(this);
        v.setBackground(new Ornaments.Rule(Ui.color(this, R.color.gold)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 16));
        p.leftMargin = Ui.dp(this, 60);
        p.rightMargin = Ui.dp(this, 60);
        v.setLayoutParams(p);
        return v;
    }

    private View chips() {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[] names = {"الكل", "الصباح", "المساء", "متنوعة"};
        int[] icons = {R.drawable.adhkar_chip_star, R.drawable.adhkar_chip_sun,
                R.drawable.adhkar_chip_moon, R.drawable.adhkar_chip_star};
        for (int i = 0; i < names.length; i++) {
            final int which = i;
            boolean on = chip == i;
            LinearLayout pill = Ui.row(this);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(on ? Ui.round(this, R.color.brand, 22)
                    : Ui.stroked(this, R.color.surface, 22, R.color.gold_edge, 1));
            Ui.pad(pill, this, 6, 8, 6, 8);
            ImageView ic = Ui.icon(this, icons[i], 15);
            pill.addView(ic);
            TextView t = Ui.text(this, names[i], 12.5f,
                    on ? R.color.on_brand : R.color.text_primary, on);
            Ui.margin(t, this, 5, 0, 0, 0);
            pill.addView(t);
            pill.setOnClickListener(v -> {
                chip = which;
                setScreen(build(), false);
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) p.setMarginStart(Ui.dp(this, 6));
            row.addView(pill, p);
        }
        return row;
    }

    /**
     * His card, read right to left: the round chevron at the right edge, then the title, the
     * subtitle and the count pill, and the wide rounded thumbnail at the left edge.
     */
    private View card(final int which) {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.stroked(this, R.color.surface, 20, R.color.gold_edge, 1));
        card.setElevation(Ui.dp(this, 2));
        Ui.pad(card, this, 12, 12, 12, 12);

        FrameLayout go = new FrameLayout(this);
        go.setBackground(Ui.round(this, R.color.brand, 999));
        ImageView chev = Ui.icon(this, R.drawable.ic_back, 16);
        chev.setRotation(180f);
        chev.setColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams chp = new FrameLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16));
        chp.gravity = Gravity.CENTER;
        go.addView(chev, chp);
        card.addView(go, new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.setMarginStart(Ui.dp(this, 12));
        card.addView(col, cp);

        col.addView(Ui.text(this, CARD_TITLES[which], 15, R.color.text_primary, true));
        TextView sub = Ui.text(this, CARD_SUBS[which], 11.5f, R.color.text_muted, false);
        Ui.margin(sub, this, 0, 2, 0, 0);
        col.addView(sub);

        TextView pill = Ui.text(this, "( " + Digits.ar(countFor(which)) + " ذكرا )", 11.5f,
                R.color.gold, true);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(Ui.stroked(this, R.color.surface_alt, 12, R.color.gold_edge, 1));
        pill.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
        LinearLayout.LayoutParams plp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(this, 6);
        col.addView(pill, plp);

        FrameLayout thumb = new FrameLayout(this);
        // His illustration originals, cut from the flat black sheet at native resolution and
        // pre-composited into his 300x118 wide rounded shape. No upscale, nothing redrawn.
        thumb.setBackground(Ui.stroked(this, R.color.surface_alt, 14, R.color.gold_edge, 1));
        ImageView photo = new ImageView(this);
        photo.setImageResource(CARD_THUMBS[which]);
        photo.setScaleType(ImageView.ScaleType.FIT_XY);
        FrameLayout.LayoutParams ph = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        ph.setMargins(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
        thumb.addView(photo, ph);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 48));
        tp.setMarginStart(Ui.dp(this, 10));
        card.addView(thumb, tp);

        card.setOnClickListener(v -> open(which));
        return card;
    }

    private void open(int which) {
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        if (which == 2) {
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 1);      // متنوعة: the whole book
        } else if (which == 3) {
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 28);     // النوم
        } else {
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);     // the book's one chapter
            i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, CARD_TITLES[which]);
        }
        startActivity(i);
    }

    private View favouritesButton() {
        LinearLayout btn = Ui.row(this);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.stroked(this, R.color.brand, 26, R.color.gold, 1));
        btn.setElevation(Ui.dp(this, 3));
        Ui.pad(btn, this, 16, 13, 16, 13);
        btn.addView(Ui.icon(this, R.drawable.i3_star, 20));
        TextView t = Ui.text(this, "المفضلة", 15, R.color.on_brand, true);
        Ui.margin(t, this, 8, 0, 0, 0);
        btn.addView(t);
        btn.setOnClickListener(v -> startActivity(new Intent(this, FavouritesActivity.class)));
        return btn;
    }
}
