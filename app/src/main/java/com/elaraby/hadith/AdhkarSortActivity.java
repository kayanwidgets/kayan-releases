package com.elaraby.hadith;

import android.app.AlertDialog;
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
 * رتّب أذكارك — the reader moves a card up or down and the badges renumber by position. The order is
 * saved as he moves, so leaving the screen and coming back finds it as he left it, and the list
 * behind reads the same order.
 *
 * Reordering is presentation only: nothing here writes to a text, a count, a number or a takhrij.
 */
public class AdhkarSortActivity extends BaseActivity {

    public static final String EXTRA_FILTER = "sort_filter";

    private static final int CHAPTER = 27;

    private String filter = "morning";
    private final List<Adhkar.Dhikr> items = new ArrayList<>();
    private LinearLayout cards;
    private String touched;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        if ("evening".equals(getIntent().getStringExtra(EXTRA_FILTER))) filter = "evening";
        Adhkar.Chapter ch = Adhkar.chapter(CHAPTER);
        if (ch != null) {
            items.addAll(AdhkarOrder.apply(this, CHAPTER, filter, ch.items(filter)));
        }
        setScreen(build(), false);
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

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        // the file shows no scrollbar; the list still scrolls
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 10);
        cards = Ui.column(this);
        body.addView(cards);
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(note());
        page.addView(footer());
        return page;
    }

    private View header() {
        LinearLayout head = Ui.column(this);
        Ui.pad(head, this, 16, 10, 16, 4);
        LinearLayout top = Ui.row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(top);

        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(Ui.color(this, R.color.brand), PorterDuff.Mode.SRC_IN);
        back.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));

        // the file's header sits at the reading edge: the chevron, then the title in Amiri,
        // then the note under both, all right-aligned
        TextView t = Ui.text(this, "رتّب أذكارك", 30, R.color.brand, true);
        t.setTypeface(Ui.title(this));
        t.setGravity(Gravity.START);
        t.setIncludeFontPadding(false);
        top.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView s = Ui.text(this, "اسحب البطاقة أو استخدم الأسهم", 11.5f,
                R.color.text_muted, false);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.START);
        head.addView(s);
        return head;
    }

    private View note() {
        TextView n = Ui.text(this,
                "الترتيب للعرض فقط. لا يغيّر النص ولا التخريج ولا العدد", 12.5f,
                R.color.text_secondary, false);
        n.setTypeface(Ui.naskh(this));
        n.setGravity(Gravity.CENTER);
        // a clear band of its own between the last card and the two buttons, so it cannot be
        // read as a caption under them
        Ui.pad(n, this, 8, 14, 8, 14);
        n.setBackgroundColor(Ui.color(this, R.color.bg));
        return n;
    }

    private View footer() {
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER);
        Ui.pad(bar, this, 16, 8, 16, 16);

        TextView reset = Ui.text(this, "رجوع للأصل", 14, R.color.brand, true);
        reset.setTypeface(Ui.naskh(this));
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(Ui.stroked(this, R.color.surface, 14, R.color.brand, 1.5f));
        Ui.pad(reset, this, 10, 12, 10, 12);
        reset.setOnClickListener(v -> askReset());
        bar.addView(reset, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        bar.addView(Ui.hspace(this, 10));

        TextView done = Ui.text(this, "تم", 14, R.color.on_brand, true);
        done.setTypeface(Ui.naskh(this));
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.round(this, R.color.brand, 14));
        Ui.pad(done, this, 10, 12, 10, 12);
        done.setOnClickListener(v -> finish());
        bar.addView(done, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    private void fill() {
        if (cards == null) return;
        cards.removeAllViews();
        for (int i = 0; i < items.size(); i++) cards.addView(card(items.get(i), i));
    }

    private View card(final Adhkar.Dhikr d, final int position) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        boolean on = d.id.equals(touched);
        box.setBackground(on
                ? Ui.stroked(this, R.color.surface, 16, R.color.brand, 2f)
                : Ui.stroked(this, R.color.surface, 16, R.color.gold_edge, 1));
        Ui.pad(box, this, 12, 12, 12, 12);

        TextView badge = Ui.text(this, Digits.ar(position + 1), 13,
                on ? R.color.on_brand : R.color.brand, true);
        badge.setGravity(Gravity.CENTER);
        badge.setTypeface(Ui.naskh(this));
        badge.setBackground(Ui.round(this, on ? R.color.brand : R.color.surface_alt, 999));
        box.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));

        LinearLayout words = Ui.column(this);
        TextView t = Ui.text(this, d.text.trim(), 15, R.color.text_primary, false);
        t.setTypeface(Ui.naskh(this));
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(t);
        if (d.countText != null && !d.countText.trim().isEmpty()) {
            TextView chip = Ui.text(this, "(" + d.countText.trim() + ")", 11.5f, R.color.brand, true);
            chip.setTypeface(Ui.naskh(this));
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.stroked(this, R.color.surface, 12, R.color.gold_edge_soft, 1));
            Ui.pad(chip, this, 10, 4, 10, 4);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.topMargin = Ui.dp(this, 6);
            words.addView(chip, cp);
        }
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wp.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        box.addView(words, wp);

        LinearLayout arrows = Ui.column(this);
        arrows.setGravity(Gravity.CENTER);
        arrows.addView(arrow(true, position == 0, () -> move(position, -1)));
        arrows.addView(arrow(false, position == items.size() - 1, () -> move(position, 1)));
        box.addView(arrows, new LinearLayout.LayoutParams(
                Ui.dp(this, 40), ViewGroup.LayoutParams.WRAP_CONTENT));

        box.setOnClickListener(v -> {
            touched = d.id;
            fill();
        });

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.setMargins(0, 0, 0, Ui.dp(this, 10));
        box.setLayoutParams(bp);
        return box;
    }

    private View arrow(boolean up, boolean dim, final Runnable action) {
        ImageView t = new ImageView(this);
        t.setImageResource(R.drawable.ic_back);
        t.setRotation(up ? 90f : 270f);
        t.setColorFilter(Ui.color(this, dim ? R.color.text_muted : R.color.brand),
                PorterDuff.Mode.SRC_IN);
        t.setBackground(Ui.round(this, R.color.surface_alt, 10));
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        t.setAlpha(dim ? 0.4f : 1f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                Ui.dp(this, 34), Ui.dp(this, 30));
        p.setMargins(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
        t.setLayoutParams(p);
        if (!dim) t.setOnClickListener(v -> action.run());
        return t;
    }

    private void move(int from, int delta) {
        int to = from + delta;
        if (to < 0 || to >= items.size()) return;
        Adhkar.Dhikr d = items.remove(from);
        items.add(to, d);
        touched = d.id;
        AdhkarOrder.save(this, CHAPTER, filter, items);
        fill();
    }

    private void askReset() {
        final AlertDialog dialog = new AlertDialog.Builder(this).create();
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.round(this, R.color.surface, 18));
        Ui.pad(box, this, 20, 18, 20, 14);

        TextView title = Ui.text(this, "ترجع للترتيب الأصلي؟", 16, R.color.brand, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView body = Ui.text(this,
                "سيلغى ترتيبك الذي رتّبه، ويعود كما في الأصل. لا يمكن استرجاعه بعد ذلك.",
                12.5f, R.color.text_secondary, false);
        body.setTypeface(Ui.naskh(this));
        body.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = Ui.dp(this, 8);
        box.addView(body, bp);

        LinearLayout buttons = Ui.row(this);
        buttons.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = Ui.dp(this, 16);
        box.addView(buttons, rp);

        TextView reset = Ui.text(this, "رجوع للأصل", 13.5f, R.color.brand, true);
        reset.setTypeface(Ui.naskh(this));
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(Ui.stroked(this, R.color.surface, 12, R.color.brand, 1.5f));
        Ui.pad(reset, this, 8, 11, 8, 11);
        reset.setOnClickListener(v -> {
            AdhkarOrder.reset(this, CHAPTER, filter);
            Adhkar.Chapter ch = Adhkar.chapter(CHAPTER);
            items.clear();
            if (ch != null) items.addAll(ch.items(filter));
            touched = null;
            fill();
            dialog.dismiss();
        });
        buttons.addView(reset, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        buttons.addView(Ui.hspace(this, 10));

        TextView cancel = Ui.text(this, "إلغاء", 13.5f, R.color.on_brand, true);
        cancel.setTypeface(Ui.naskh(this));
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(Ui.round(this, R.color.brand, 12));
        Ui.pad(cancel, this, 8, 11, 8, 11);
        cancel.setOnClickListener(v -> dialog.dismiss());
        buttons.addView(cancel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        dialog.setView(box);
        dialog.show();
    }
}
