package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * One list of the day-and-night chapter, as cards: the badge, the words, and the print's own count
 * chip. The two lists are different lists — the morning is not the evening — so the segment at the
 * top switches between them and the count line says which card of how many is showing.
 *
 * The order is the reader's if he has sorted it, otherwise the book's. The words, the counts and
 * the takhrij come from the dataset and are never touched here.
 */
public class AdhkarListActivity extends BaseActivity {

    public static final String EXTRA_FILTER = "list_filter";
    public static final String EXTRA_TITLE = "list_title";

    private static final int CHAPTER = 27;

    private String filter = "morning";
    private String chapterTitle = "أذكار الصباح والمساء";
    private LinearLayout cards;
    private TextView countLine;
    private ScrollView scroll;
    private final List<Adhkar.Dhikr> shown = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        String f = getIntent().getStringExtra(EXTRA_FILTER);
        if ("evening".equals(f)) filter = "evening";
        String t = getIntent().getStringExtra(EXTRA_TITLE);
        if (t != null && !t.isEmpty()) chapterTitle = t;
        setScreen(build(), true);
        fill();
    }

    @Override
    protected int tabIndex() {
        return TAB_ADHKAR;
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Ui.color(this, R.color.bg));
        page.addView(header());
        page.addView(segments());
        page.addView(countRow());

        scroll = Ui.scroll(this);
        scroll.setFillViewport(true);
        cards = Ui.column(this);
        Ui.pad(cards, this, 16, 4, 16, 18);
        scroll.addView(cards);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private View header() {
        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(head, this, 16, 14, 16, 4);

        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(Ui.color(this, R.color.brand), PorterDuff.Mode.SRC_IN);
        back.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        back.setOnClickListener(v -> finish());
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));

        LinearLayout titles = Ui.column(this);
        titles.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, chapterTitle, 19, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setAutoSizeTextTypeUniformWithConfiguration(13, 19, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        titles.addView(t);
        TextView s = Ui.text(this, "الفصل " + Digits.ar(CHAPTER), 11.5f, R.color.text_muted, false);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.CENTER);
        titles.addView(s);
        head.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return head;
    }

    /** «رتّب» and the two segments, in one row, the way his reference draws them */
    private View segments() {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(row, this, 16, 6, 16, 8);

        // his reference puts «رتّب» at the far end of the row, after the two segments
        row.addView(segment("الصباح", "morning"), weight());
        row.addView(Ui.hspace(this, 8));
        row.addView(segment("المساء", "evening"), weight());
        row.addView(Ui.hspace(this, 8));
        row.addView(sortButton());
        return row;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View sortButton() {
        LinearLayout b = Ui.row(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.stroked(this, R.color.surface, 14, R.color.gold_edge_soft, 1));
        Ui.pad(b, this, 12, 9, 12, 9);
        TextView t = Ui.text(this, "رتّب", 13.5f, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        b.addView(t);
        b.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarSortActivity.class);
            i.putExtra(AdhkarSortActivity.EXTRA_FILTER, filter);
            startActivity(i);
        });
        return b;
    }

    private View segment(String label, final String which) {
        TextView t = Ui.text(this, label, 14, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        boolean on = which.equals(filter);
        t.setBackground(on
                ? Ui.stroked(this, R.color.surface, 14, R.color.gold, 1.5f)
                : Ui.round(this, R.color.surface_alt, 14));
        Ui.pad(t, this, 10, 10, 10, 10);
        t.setOnClickListener(v -> {
            if (which.equals(filter)) return;
            filter = which;
            setScreen(build(), true);
            fill();
        });
        return t;
    }

    private View countRow() {
        LinearLayout r = Ui.row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(r, this, 20, 0, 20, 6);
        countLine = Ui.text(this, "", 11.5f, R.color.text_muted, false);
        countLine.setTypeface(Ui.naskh(this));
        countLine.setGravity(Gravity.END);
        r.addView(countLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // coming back from the sort screen: the list must show the order he left it in
        if (cards != null) fill();
    }

    private void fill() {
        if (cards == null) return;
        Adhkar.Chapter ch = Adhkar.chapter(CHAPTER);
        if (ch == null) return;
        List<Adhkar.Dhikr> base = ch.items(filter);
        shown.clear();
        shown.addAll(AdhkarOrder.apply(this, CHAPTER, filter, base));
        cards.removeAllViews();
        for (int i = 0; i < shown.size(); i++) cards.addView(card(shown.get(i), i));
        int done = 0;
        for (Adhkar.Dhikr d : shown) if (Adhkar.Progress.done(this, filter != null ? filter : ("ch" + CHAPTER), d)) done++;
        if (shown.isEmpty()) {
            countLine.setText("");
        } else if (done == 0) {
            countLine.setText(Digits.ar(shown.size()) + " ذكرًا · لم تبدأ بعد");
        } else {
            countLine.setText("أنجزت " + Digits.ar(done) + " من " + Digits.ar(shown.size()));
        }
    }


    /**
     * معاينة الكارت: أول الذكر لا آخره، وتُقصّ عند نهاية كلمة لا في وسطها.
     * ١١٠ حرفًا تكفي لأربعة سطور حتى مع الخط الكبير (١٫٣)، فمافيش قص جوه كلمة.
     */
    private static String preview(String s) {
        if (s == null) return "";
        String t = s.replace('\n', ' ').replaceAll("\\s+", " ").trim();
        int max = 110;
        if (t.length() <= max) return t;
        int cut = t.lastIndexOf(' ', max);
        if (cut < max / 2) cut = max;
        return t.substring(0, cut).trim() + " …";
    }

    private View card(final Adhkar.Dhikr d, final int position) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.TOP);
        box.setBackground(Ui.stroked(this, R.color.surface, 16, R.color.gold_edge_soft, 1));
        Ui.pad(box, this, 14, 14, 14, 14);

        TextView badge = Ui.text(this, Digits.ar(position + 1), 13, R.color.brand, true);
        badge.setGravity(Gravity.CENTER);
        badge.setTypeface(Ui.naskh(this));
        badge.setBackground(Ui.round(this, R.color.surface_alt, 999));
        box.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));

        LinearLayout words = Ui.column(this);
        TextView t = Ui.text(this, preview(d.textFor(filter)), 15, R.color.text_primary, false);
        t.setTypeface(Ui.naskh(this));
        t.setMaxLines(4);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        words.addView(t);

        if (d.countText != null && !d.countText.trim().isEmpty()) {
            TextView chip = Ui.text(this, "(" + d.countLabel() + ")", 11.5f,
                    R.color.brand, true);
            chip.setTypeface(Ui.naskh(this));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.stroked(this, R.color.surface, 12, R.color.gold_edge_soft, 1));
            Ui.pad(chip, this, 10, 4, 10, 4);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.topMargin = Ui.dp(this, 8);
            words.addView(chip, cp);
        }

        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wp.setMargins(Ui.dp(this, 10), 0, 0, 0);
        box.addView(words, wp);

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.setMargins(0, 0, 0, Ui.dp(this, 10));
        box.setLayoutParams(bp);

        box.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarChapterActivity.class);
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, CHAPTER);
            i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, chapterTitle);
            i.putExtra(AdhkarChapterActivity.EXTRA_FILTER, filter);
            i.putExtra(AdhkarChapterActivity.EXTRA_INDEX, position);
            startActivity(i);
        });
        return box;
    }
}
