package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.graphics.Canvas;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.daily.Wird;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

import java.time.LocalDate;
import java.util.List;

/** الورد اليومي: five hadiths a day, what is left of them, and the streak. */
public class WirdActivity extends BaseActivity {

    private static final String[] DAYS = {
            "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"};
    private static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(build(), false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // a hadith read on the detail screen comes back marked
        setScreen(build(), false);
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, getString(R.string.wird_title), true));

        ScrollView sv = Ui.scroll(this);
        sv.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 24);
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        String today = Wird.today();
        List<String> ids = Wird.idsFor(this, today);
        int read = Wird.readCount(this, today);

        body.addView(hero(ids.size(), read));
        body.addView(Ui.spacer(this, 14));
        body.addView(streakCard());

        if (ids.isEmpty()) return page;

        body.addView(Ui.spacer(this, 22));
        LinearLayout head = Ui.row(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView t = Ui.section(this, getString(R.string.wird_list_title));
        head.addView(t);
        TextView sub = Ui.caption(this, getString(R.string.wird_list_sub));
        sub.setSingleLine(false);          // wraps instead of running off the left edge
        head.addView(sub, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(head);
        body.addView(Ui.spacer(this, 10));
        body.addView(list(ids, today));
        return page;
    }

    // --------------------------------------------------------------- the hero

    private View hero(int total, int read) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.gradient(this, R.color.daily_grad_start, R.color.daily_grad_end, 24, true));
        card.setElevation(Ui.dp(this, 2));
        Ui.pad(card, this, 20, 16, 20, 18);

        LinearLayout top = Ui.row(this);
        top.setBaselineAligned(false);
        boolean night = com.elaraby.hadith.ui.ThemeManager.isDark(this);
        TextView label = Ui.text(this, getString(R.string.wird_label), 13,
                night ? R.color.brand_deep : R.color.on_brand, true);
        label.setBackground(Ui.round(this, night ? R.color.gold_soft : R.color.brand, 20));
        label.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        top.addView(label);
        // the date itself takes the leftover width, so no spacer in between
        // the whole date stays: no shortened form, no cut weekday. It takes the room
        // that is left next to the pill and shrinks its own type until it fits.
        TextView date = Ui.text(this, arabicDate(), 12.5f, R.color.daily_text, false);
        date.setAlpha(0.92f);
        date.setSingleLine(true);
        date.setEllipsize(null);
        date.setGravity(Gravity.END);
        date.setAutoSizeTextTypeUniformWithConfiguration(8, 13, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dp2.setMarginStart(Ui.dp(this, 6));
        date.setLayoutParams(dp2);
        top.addView(date);
        card.addView(top);

        card.addView(Ui.spacer(this, 10));

        LinearLayout num = Ui.row(this);
        num.setGravity(Gravity.CENTER);
        num.setBaselineAligned(false);
        boolean none = read == 0;
        TextView big = Ui.text(this, none ? getString(R.string.wird_start) : Digits.ar(read),
                none ? 34 : 52, R.color.num_ink, true);
        big.setTypeface(none ? Ui.naskh(this) : Ui.display(this));
        big.setIncludeFontPadding(false);
        num.addView(big);
        if (!none) {
            TextView of = Ui.text(this, getString(R.string.wird_of, Digits.ar(total)), 17,
                    R.color.daily_text, true);
            of.setAlpha(0.85f);
            LinearLayout.LayoutParams op = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            op.setMarginStart(Ui.dp(this, 8));
            num.addView(of, op);
        }
        card.addView(num);

        card.addView(Ui.spacer(this, 10));

        LinearLayout segs = Ui.row(this);
        segs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (int i = 0; i < total; i++) {
            View seg = new View(this);
            seg.setBackground(i < read
                    ? Ui.round(this, R.color.gold, 4)
                    : Ui.stroked(this, android.R.color.transparent, 4, R.color.gold_deep, 1.2f));
            seg.setAlpha(i < read ? 1f : 0.5f);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 7), 1f);
            p.setMarginEnd(i < total - 1 ? Ui.dp(this, 6) : 0);
            segs.addView(seg, p);
        }
        card.addView(segs);

        card.addView(Ui.spacer(this, 12));
        String line;
        // the count is always spelled out: the Arabic-Indic ٥ is a ring and reads as a zero
        int left = total - read;
        if (left <= 0) line = getString(R.string.wird_done_all);
        else if (left == 1) line = getString(R.string.wird_left_one);
        else if (left == 2) line = getString(R.string.wird_left_two);
        else if (left == 3) line = getString(R.string.wird_left_three);
        else if (left == 4) line = getString(R.string.wird_left_four);
        else line = getString(R.string.wird_left_five);
        TextView hint = Ui.text(this, line, 13, R.color.daily_text, false);
        hint.setAlpha(0.85f);
        hint.setGravity(Gravity.CENTER);
        hint.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(hint);
        return card;
    }

    // ------------------------------------------------------------- the streak

    private View streakCard() {
        int streak = Wird.streak(this);
        int best = Wird.best(this);

        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.gradient(this, R.color.card_grad_start, R.color.card_grad_end, 24, false));
        card.setElevation(Ui.dp(this, 2));
        Ui.pad(card, this, 16, 16, 16, 16);

        FrameLayout badge = new FrameLayout(this);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 58));
        badge.setLayoutParams(bp);
        badge.setBackground(Ui.round(this, R.color.gold, 29));
        ImageView star = Ui.icon(this, R.drawable.i3_star, 30);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        sp.gravity = Gravity.CENTER;
        badge.addView(star, sp);
        card.addView(badge);

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.setMarginStart(Ui.dp(this, 14));
        card.addView(col, cp);

        TextView cap = Ui.text(this, getString(R.string.wird_streak_title), 12.5f,
                R.color.on_brand, false);
        cap.setAlpha(0.78f);
        col.addView(cap);

        String days = streak == 0 ? getString(R.string.wird_streak_none)
                : getString(R.string.wird_streak_days, Digits.ar(streak));
        TextView main = Ui.text(this, days, streak == 0 ? 15 : 20, R.color.on_brand, true);
        LinearLayout.LayoutParams mp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Ui.dp(this, 2);
        col.addView(main, mp);

        if (best > 0) {
            TextView b = Ui.text(this, getString(R.string.wird_best, Digits.ar(best)), 11.5f,
                    R.color.gold_soft, false);
            LinearLayout.LayoutParams bp2 = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            bp2.topMargin = Ui.dp(this, 3);
            col.addView(b, bp2);
        }
        return card;
    }

    // --------------------------------------------------------------- the list

    private View list(List<String> ids, String today) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 22));
        Ui.pad(card, this, 6, 6, 6, 6);

        HadithRepository repo = HadithRepository.get(this);
        for (int i = 0; i < ids.size(); i++) {
            final String id = ids.get(i);
            Hadith h = null;
            try {
                h = repo.get(id);
            } catch (Exception ignored) {
            }
            if (h == null) continue;
            if (i > 0) card.addView(Ui.divider(this));
            card.addView(row(h, i + 1, Wird.isRead(this, today, id)));
        }
        return card;
    }

    private View row(final Hadith h, int index, boolean read) {
        LinearLayout r = Ui.row(this);
        r.setBaselineAligned(false);
        Ui.pad(r, this, 10, 12, 10, 12);
        r.setBackgroundColor(0x00000000);

        TextView badge = Ui.text(this, Digits.ar(index), 13,
                read ? R.color.brand_deep : R.color.text_secondary, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(read ? Ui.round(this, R.color.gold_soft, 16)
                : Ui.round(this, R.color.chip_bg, 16));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        r.addView(badge, bp);

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.setMarginStart(Ui.dp(this, 10));
        cp.setMarginEnd(Ui.dp(this, 10));
        r.addView(col, cp);

        String src = "صحيح " + ("muslim".equals(h.coll) ? "مسلم" : "البخاري")
                + " · رقم " + Digits.ar(numberOf(h));
        TextView s = Ui.text(this, src, 11.5f, R.color.text_secondary, false);
        s.setMaxLines(1);
        s.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(s);

        TextView body = Ui.text(this, h.matn == null || h.matn.isEmpty() ? h.text : h.matn,
                15 * com.elaraby.hadith.ui.ThemeManager.readingFactor(this),
                R.color.text_primary, false);
        body.setTypeface(Ui.naskh(this));
        body.setMaxLines(2);
        body.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams bpl = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        bpl.topMargin = Ui.dp(this, 3);
        col.addView(body, bpl);

        if (read) {
            View tick = new View(this) {
                private final android.graphics.Paint p = new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG);
                private final android.graphics.Path path = new android.graphics.Path();

                @Override
                protected void onDraw(Canvas cv) {
                    float w = getWidth(), h = getHeight();
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    p.setColor(Ui.color(getContext(), R.color.gold));
                    cv.drawCircle(w / 2f, h / 2f, Math.min(w, h) / 2f, p);
                    p.setStyle(android.graphics.Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(2f, w * 0.11f));
                    p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                    p.setColor(Ui.color(getContext(), R.color.brand_deep));
                    path.reset();
                    path.moveTo(w * 0.29f, h * 0.52f);
                    path.lineTo(w * 0.44f, h * 0.67f);
                    path.lineTo(w * 0.72f, h * 0.35f);
                    cv.drawPath(path, p);
                }
            };
            r.addView(tick, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        } else {
            View ring = new View(this);
            ring.setBackground(Ui.stroked(this, android.R.color.transparent, 11,
                    R.color.text_muted, 1.5f));
            r.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        }

        r.setOnClickListener(v -> {
            Wird.markRead(this, Wird.today(), h.id);
            Intent i = new Intent(this, HadithDetailActivity.class);
            i.putExtra(HadithDetailActivity.EXTRA_ID, h.id);
            startActivity(i);
        });
        return r;
    }

    private static int numberOf(Hadith h) {
        String c = h.citation();
        try {
            return Integer.parseInt(c);
        } catch (Exception e) {
            return h.number == null ? 0 : h.number;
        }
    }

    private String shortDate() {
        LocalDate d = LocalDate.now();
        return Digits.ar(d.getDayOfMonth()) + " " + MONTHS[d.getMonthValue() - 1];
    }

    private String arabicDate() {
        LocalDate d = LocalDate.now();
        return DAYS[d.getDayOfWeek().getValue() - 1] + " " + Digits.ar(d.getDayOfMonth())
                + " " + MONTHS[d.getMonthValue() - 1];
    }
}
