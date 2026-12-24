package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.R;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.data.Highlighter;

import java.util.List;

/** Reusable surfaces: library tiles, the daily card, a search result row. */
public final class Cards {

    private Cards() {}

    public static String sourceName(Context c, String coll) {
        return HadithRepository.BUKHARI.equals(coll)
                ? c.getString(R.string.bukhari) : c.getString(R.string.muslim);
    }

    public static View tile(Context c, int iconRes, String title, String subtitle, View.OnClickListener click) {
        LinearLayout card = Ui.column(c);
        card.setPadding(Ui.dp(c, 16), Ui.dp(c, 16), Ui.dp(c, 16), Ui.dp(c, 16));
        GradientDrawable tile = Ui.gradient(c, R.color.card_grad_start, R.color.card_grad_end, 22, true);
        tile.setStroke(Math.max(1, Ui.dp(c, 1)), Ui.color(c, R.color.gold_edge));
        card.setBackground(tile);
        card.setElevation(Ui.dp(c, 4));
        card.addView(Ui.icon(c, iconRes, 56));
        TextView t = Ui.text(c, title, 15, R.color.on_brand, true);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        // a narrow screen with bold 130% must shrink the name, never cut it to "صحيح البخ..."
        t.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(c, 10);
        card.addView(t, tp);
        // One line, and never a fixed parent height: a clipped subtitle is what
        // showed up as a lone dot under every tile name on the phone.
        TextView s = Ui.text(c, subtitle, 11.5f, R.color.gold_soft, false);
        s.setMaxLines(1);
        s.setEllipsize(TextUtils.TruncateAt.END);
        s.setIncludeFontPadding(false);
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(c, 2);
        card.addView(s, sp);
        card.setOnClickListener(click);
        card.setMinimumHeight(Ui.dp(c, 148));
        card.setGravity(android.view.Gravity.CENTER);
        return card;
    }

    /** The gold-cream daily card: 3D book on the left, words on the right, as in his mockup. */
    public static View daily(Context c, String label, String body, String meta, View.OnClickListener click) {
        LinearLayout card = Ui.row(c);
        card.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14));
        card.setBackground(Ui.gradient(c, R.color.daily_grad_start, R.color.daily_grad_end, 22, false));
        card.setElevation(Ui.dp(c, 2));
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);

        card.addView(Ui.icon(c, R.drawable.i3_book_open, 56));

        LinearLayout col = Ui.column(c);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.setMarginStart(Ui.dp(c, 12));
        card.addView(col, cp);

        TextView l = Ui.text(c, label, 15, R.color.brand, true);
        col.addView(l);

        TextView b = Ui.text(c, body, 14 * ThemeManager.readingFactor(c), R.color.daily_text, false);
        b.setTypeface(Ui.naskh(c));
        b.setMaxLines(2);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setLineSpacing(Ui.dp(c, 3), 1f);
        LinearLayout.LayoutParams bp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = Ui.dp(c, 4);
        col.addView(b, bp);

        TextView m = Ui.text(c, meta, 11, R.color.daily_text, false);
        m.setAlpha(0.72f);
        LinearLayout.LayoutParams mp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Ui.dp(c, 4);
        col.addView(m, mp);

        card.setOnClickListener(click);
        return card;
    }

    public static View resultRow(Context c, HadithRepository.Hit hit, boolean showNarrator,
                                 View.OnClickListener click) {
        return resultRow(c, hit, showNarrator, null, click);
    }

    /** Same row, with the words the reader searched for marked inside the opening line. */
    public static View resultRow(Context c, HadithRepository.Hit hit, boolean showNarrator,
                                 String query, View.OnClickListener click) {
        LinearLayout card = Ui.row(c);
        card.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14));
        card.setBackground(Ui.stroked(c, R.color.surface, 18, R.color.divider, 1));
        card.setElevation(Ui.dp(c, 1));
        card.setGravity(android.view.Gravity.TOP);

        // each collection keeps its own 3D mark in the row
        ImageView mark = Ui.icon(c, rowMark(hit), 42);
        LinearLayout.LayoutParams mk = new LinearLayout.LayoutParams(Ui.dp(c, 46), Ui.dp(c, 46));
        mk.setMarginEnd(Ui.dp(c, 12));
        card.addView(mark, mk);

        LinearLayout col = Ui.column(c);
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // his rows open with the hadith's own words, not the chain of narrators
        String matn = hit.matn == null ? "" : hit.matn.replace('\n', ' ').trim();
        String full = matn.isEmpty()
                ? (hit.text == null ? "" : hit.text.replace('\n', ' ').trim()) : matn;
        String title = openingWords(full, 4);

        CharSequence shown = title;
        if (query != null && !query.trim().isEmpty()) {
            shown = highlight(c, title, Highlighter.spans(title, query));
        }
        TextView titleView = Ui.text(c, shown, 17 * ThemeManager.readingFactor(c), R.color.text_primary, true);
        titleView.setTypeface(Ui.naskh(c));
        titleView.setMaxLines(2);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(titleView);

        // his rows carry the opening words and the source line only, no preview

        LinearLayout foot = Ui.row(c);
        LinearLayout.LayoutParams fp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        fp.topMargin = Ui.dp(c, 10);
        col.addView(foot, fp);

        // One line when it fits, two when it does not: a narrator cut to «أب...» is worse
        // than a slightly taller row.
        String footText = sourceLine(c, hit);
        if (showNarrator && hit.companion != null && !hit.companion.isEmpty()) {
            footText = footText + " · " + hit.companion;
        }
        TextView footView = Ui.text(c, footText, 11.5f, R.color.text_secondary, true);
        footView.setMaxLines(2);
        footView.setEllipsize(TextUtils.TruncateAt.END);
        foot.addView(footView);
        card.setOnClickListener(click);
        return card;
    }

    /** His result rows carry different 3D objects, not one repeated mark. */
    private static final int[] ROW_MARKS = {
            R.drawable.i3_scroll, R.drawable.i3_bookmark, R.drawable.i3_misbaha, R.drawable.i3_lantern};

    static int rowMark(HadithRepository.Hit hit) {
        int h = hit.id == null ? 0 : Math.abs(hit.id.hashCode());
        return ROW_MARKS[h % ROW_MARKS.length];
    }

    /** الرقم اللي المستخدم كتبه في البحث، أو -1 لو البحث مش برقم */
    private static int searchedNumber = -1;

    public static void setSearchedNumber(int n) {
        searchedNumber = n;
    }

    public static String sourceLine(Context c, HadithRepository.Hit hit) {
        String num = com.elaraby.hadith.prayer.PrayerTimes.digits(hit.citation());
        String line = sourceName(c, hit.coll)
                + (num.isEmpty() ? "" : " · " + c.getString(R.string.number) + " " + num);
        // المستخدم بيدوّر برقم شافه في مكان تاني: لو رقم الطبعة مختلف نقول له بأدب
        // إنه بحث برقم كذا، بدل ما يشوف رقمًا مختلفًا ويفتكر التطبيق غلط
        if (searchedNumber > 0 && hit.number != null && hit.number != searchedNumber) {
            line = line + " · بحثت بـ" + com.elaraby.hadith.prayer.PrayerTimes.digits(searchedNumber);
        }
        return line;
    }

    public static CharSequence highlight(Context c, String text, List<Highlighter.Span> spans) {
        if (spans == null || spans.isEmpty()) return text;
        SpannableString s = new SpannableString(text);
        for (Highlighter.Span sp : spans) {
            if (sp.start < 0 || sp.end > text.length() || sp.start >= sp.end) continue;
            s.setSpan(new ForegroundColorSpan(Ui.color(c, R.color.highlight)), sp.start, sp.end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new StyleSpan(Typeface.BOLD), sp.start, sp.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    /** The first few words, always ending on a word boundary. */
    public static String openingWords(String text, int words) {
        if (text == null) return "";
        String[] parts = text.trim().split("\\s+");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.length && i < words; i++) {
            if (b.length() > 0) b.append(' ');
            b.append(parts[i]);
        }
        return b.toString();
    }

    public static String excerpt(String text, int max) {
        if (text == null) return "";
        String t = text.replace('\n', ' ').trim();
        if (t.length() <= max) return t;
        return t.substring(0, max).trim() + "…";
    }
}
