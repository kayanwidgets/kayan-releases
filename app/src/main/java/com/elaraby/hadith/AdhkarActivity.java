package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.ListRow;
import com.elaraby.hadith.ui.RingView;
import com.elaraby.hadith.ui.Ui;

/**
 * الأذكار: the header over the mosque, today's ring, the filter strip, the category cards and
 * then the book's own 132 بابًا. Every number here is counted from the dataset and from his
 * own taps today; nothing is a placeholder.
 */
public class AdhkarActivity extends BaseActivity {

    private static final String ALL = "الكل";

    private String selected = ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        if (savedInstanceState != null) {
            String s = savedInstanceState.getString("selected");
            if (s != null) selected = s;
        }
        setScreen(build(), false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("selected", selected);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // taps made inside a باب must show on the ring the moment he comes back
        setScreen(build(), false);
    }

    private View build() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.color(this, R.color.bg));
        LinearLayout page = Ui.column(this);
        page.setPadding(0, 0, 0, 0);
        page.addView(header());

        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 28);
        body.addView(todayCard());
        Ui.spacer(this, 14);
        body.addView(strip());
        Ui.spacer(this, 12);

        if (ALL.equals(selected)) {
            body.addView(themeGrid());
            Ui.spacer(this, 14);
            body.addView(Ui.section(this, "الأبواب"));
            Ui.spacer(this, 8);
        }
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            if (!ALL.equals(selected)) {
                String theme = Adhkar.themeOf(ch.num);
                if (theme == null || !theme.equals(selected)) continue;
            }
            body.addView(row(ch));
            Ui.spacer(this, 8);
        }
        page.addView(body);
        scroll.addView(page);
        return scroll;
    }

    /** the picked photograph, cropped to the header shape, with the title over the sky */
    private View header() {
        FrameLayout frame = new FrameLayout(this);
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.adhkar_header);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = Math.round(w * 1000f / 1920f);
        frame.addView(art, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, h));

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = Ui.text(this, "الأذكار", 30, R.color.gold, true);
        title.setTypeface(Ui.title(this));
        title.setIncludeFontPadding(false);
        title.setSingleLine(true);
        title.setShadowLayer(6f, 0f, 2f, 0x99000000);
        col.addView(title);
        TextView sub = Ui.text(this, "حصن المسلم من أذكار الكتاب والسنة", 12, R.color.gold_soft, false);
        sub.setGravity(Gravity.CENTER);
        sub.setShadowLayer(4f, 0f, 1f, 0x99000000);
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(this, 6);
        col.addView(sub, sp);

        // a soft scrim behind the words, so the gold holds against the clouds
        View scrim = new View(this);
        scrim.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x99000000, 0x33000000, 0x00000000}));
        frame.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(h * 0.52f)));

        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.topMargin = Math.round(h * 0.10f);
        frame.addView(col, cp);

        ImageView back = Ui.icon(this, R.drawable.ic_back, 24);
        back.setRotation(180f);
        back.setColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN);
        back.setOnClickListener(v -> finish());
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        bp.gravity = Gravity.TOP | Gravity.START;
        bp.leftMargin = Ui.dp(this, 8);
        bp.topMargin = Ui.dp(this, 8);
        frame.addView(back, bp);
        return frame;
    }

    /** «إنجاز أذكار اليوم»: the ring counts the morning-and-evening set, and says so */
    private View todayCard() {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(card, this, 16, 14, 16, 14);

        RingView ring = new RingView(this);
        Adhkar.Chapter sabah = Adhkar.chapter(27);
        int total = sabah == null ? 0 : sabah.dhikrCount();
        int done = sabah == null ? 0 : Adhkar.Progress.doneIn(this, sabah);
        ring.set(done, total);
        card.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 84)));

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.setMarginStart(Ui.dp(this, 14));
        card.addView(col, cp);
        // the ring carries the two numbers; the words beside it say which set they are
        col.addView(Ui.text(this, "إنجاز أذكار اليوم", 15, R.color.text_primary, true));
        TextView set = Ui.text(this, "أذكار الصباح والمساء", 12.5f, R.color.text_muted, false);
        Ui.margin(set, this, 0, 4, 0, 0);
        col.addView(set);
        TextView today = Ui.text(this, done >= total && total > 0 ? "أتممتها اليوم"
                : done == 0 ? "لم تبدأ بعد" : "بدأت", 11.5f, R.color.brand, false);
        Ui.margin(today, this, 0, 4, 0, 0);
        col.addView(today);
        return card;
    }

    private View strip() {
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.row(this);
        row.addView(pill(ALL));
        for (String theme : Adhkar.THEMES) {
            View gap = new View(this);
            row.addView(gap, new LinearLayout.LayoutParams(Ui.dp(this, 8), 1));
            row.addView(pill(theme));
        }
        h.addView(row);
        FrameLayout wrap = new FrameLayout(this);
        wrap.addView(h, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View fade = new View(this);
        fade.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Ui.color(this, R.color.bg), 0x00FFFFFF}));
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                Ui.dp(this, 26), ViewGroup.LayoutParams.MATCH_PARENT);
        fp.gravity = Gravity.START;
        wrap.addView(fade, fp);
        return wrap;
    }

    private View pill(final String name) {
        boolean on = name.equals(selected);
        TextView t = Ui.text(this, name, 13, on ? R.color.on_brand : R.color.text_primary, on);
        t.setGravity(Gravity.CENTER);
        t.setBackground(on ? Ui.round(this, R.color.brand, 20)
                : Ui.stroked(this, R.color.surface, 20, R.color.divider, 1));
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        t.setOnClickListener(v -> {
            selected = name;
            setScreen(build(), false);
        });
        return t;
    }

    /** the category cards: the app's own 3D icons, two to a row, each with its real counts */
    private View themeGrid() {
        LinearLayout grid = Ui.column(this);
        int[] icons = {R.drawable.i3_lantern, R.drawable.i3_moon, R.drawable.i3_mosque,
                R.drawable.i3_star, R.drawable.i3_location, R.drawable.i3_shield_check,
                R.drawable.i3_calendar_clock, R.drawable.i3_misbaha};
        for (int i = 0; i < Adhkar.THEMES.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int k = 0; k < 2 && i + k < Adhkar.THEMES.length; k++) {
                final String theme = Adhkar.THEMES[i + k];
                int chapters = 0, dhikr = 0;
                for (Adhkar.Chapter ch : Adhkar.chapters()) {
                    if (theme.equals(Adhkar.themeOf(ch.num))) {
                        chapters++;
                        dhikr += ch.dhikrCount();
                    }
                }
                View tile = Cards.tile(this, icons[i + k], theme,
                        com.elaraby.hadith.data.ArabicText.babs(chapters) + " · "
                                + com.elaraby.hadith.data.ArabicText.adhkar(dhikr), v -> {
                            selected = theme;
                            setScreen(build(), false);
                        });
                row.addView(tile, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (k == 0) {
                    View gap = new View(this);
                    row.addView(gap, new LinearLayout.LayoutParams(Ui.dp(this, 12), 1));
                }
            }
            grid.addView(row);
            if (i + 2 < Adhkar.THEMES.length) Ui.spacer(this, 12);
        }
        return grid;
    }

    private View row(final Adhkar.Chapter ch) {
        int done = Adhkar.Progress.doneIn(this, ch);
        String sub = com.elaraby.hadith.data.ArabicText.adhkar(ch.dhikrCount());
        if (done > 0) sub += " · تمّ " + Digits.ar(done);
        String theme = Adhkar.themeOf(ch.num);
        if (theme != null) sub += " · " + theme;
        return ListRow.build(this, Digits.ar(ch.num) + ". " + ch.title, sub, true, v -> {
            Intent i = new Intent(this, AdhkarChapterActivity.class);
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, ch.num);
            startActivity(i);
        });
    }
}
