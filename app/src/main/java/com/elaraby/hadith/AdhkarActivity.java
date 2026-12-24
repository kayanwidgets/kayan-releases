package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.RingView;
import com.elaraby.hadith.ui.Ui;

import java.util.Calendar;

/**
 * مكتبة الأذكار — the library as his design draws it: the arabesque header, the title panel, the
 * search frame, the «أذكار اليوم» card with the day and the fraction, then full-width rows for the
 * six sections, each carrying its own chapter count and dhikr count.
 *
 * Every number on this screen is counted from adhkar.json at the moment it is drawn: the two lists
 * of the day-and-night chapter are counted separately (morning is not evening), and the other rows
 * are counted over the chapters that carry their theme. Nothing is typed in.
 */
public class AdhkarActivity extends BaseActivity {

    private static final int CH_SABAH_MASAA = 27;

    private static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    private static final String[] WEEKDAYS = {
            "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        setScreen(build(), true);
    }

    @Override
    protected int tabIndex() {
        return TAB_ADHKAR;
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackground(Ui.paper(this));

        // the art at its own 1920:1000, fitted to the width and anchored at the top, never zoomed
        android.widget.FrameLayout hero = new android.widget.FrameLayout(this);
        hero.setClipChildren(true);
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.header_real);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        int artW = 1920, artH = 1000;
        android.graphics.drawable.Drawable ad = art.getDrawable();
        if (ad != null && ad.getIntrinsicWidth() > 0) {
            artW = ad.getIntrinsicWidth();
            artH = ad.getIntrinsicHeight();
        }
        int naturalH = Math.round(getResources().getDisplayMetrics().widthPixels
                * (float) artH / artW);
        hero.addView(art, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, naturalH,
                android.view.Gravity.TOP));
        // its foot dissolves into the page, as the file's does, instead of ending on a hard line
        View fade = new View(this);
        int bg = Ui.color(this, R.color.bg);
        fade.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bg & 0x00FFFFFF, bg}));
        android.widget.FrameLayout.LayoutParams fp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 53), android.view.Gravity.BOTTOM);
        hero.addView(fade, fp);
        page.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, naturalH));

        View head = head();
        page.addView(head);

        ScrollView scroll = Ui.scroll(this);
        scroll.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 2, 16, 6);
        body.addView(search());
        body.addView(today());
        body.addView(rows());
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        int spec = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY);
        body.measure(spec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        head.measure(spec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        // the file's art window: 290 of the 1456 frame, top-aligned, so the art's foot is cropped
        int heroH = Math.round(h * 290f / 1456f);
        hero.getLayoutParams().height = heroH;
        return page;
    }

    /** the hero: height from the mockup's 672:282 band, art scaled to width and anchored at the top */
    private static class TopCropImage extends ImageView {
        private final float ratio;
        private final android.graphics.Matrix m = new android.graphics.Matrix();

        TopCropImage(android.content.Context c, float ratio) {
            super(c);
            this.ratio = ratio;
            setScaleType(ScaleType.MATRIX);
        }

        @Override
        protected boolean setFrame(int l, int t, int r, int b) {
            boolean changed = super.setFrame(l, t, r, b);
            android.graphics.drawable.Drawable d = getDrawable();
            if (d != null && d.getIntrinsicWidth() > 0) {
                float sx = (float) (r - l) / d.getIntrinsicWidth();
                m.setScale(sx, sx);
                m.postTranslate(0, 0);
                setImageMatrix(m);
            }
            return changed;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            int exact = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY
                    ? MeasureSpec.getSize(hSpec) : 0;
            setMeasuredDimension(w, exact > 0 ? exact : Math.round(w / ratio));
        }
    }

    /** an image that takes its height from its own aspect ratio, whatever the screen measures */
    private static class AspectImage extends ImageView {
        private final float ratio;

        AspectImage(android.content.Context c, float ratio) {
            super(c);
            this.ratio = ratio;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            setMeasuredDimension(w, Math.round(w / ratio));
        }
    }

    /** the file's corner hook and dot: 13px box at 7px inset, 42% gold, one rotation per corner */
    private android.widget.FrameLayout ornaments(View inner, ViewGroup.LayoutParams lp) {
        android.widget.FrameLayout host = new android.widget.FrameLayout(this);
        host.addView(inner, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int[] grav = {Gravity.TOP | Gravity.RIGHT, Gravity.BOTTOM | Gravity.RIGHT,
                Gravity.BOTTOM | Gravity.LEFT, Gravity.TOP | Gravity.LEFT};
        float[] rot = {0f, 90f, 180f, 270f};
        for (int i = 0; i < 4; i++) {
            OrnView o = new OrnView(this);
            o.setAlpha(0.42f);
            o.setRotation(rot[i]);
            android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(
                    Ui.dp(this, 8), Ui.dp(this, 8));
            p.gravity = grav[i];
            int m = Ui.dp(this, 4);
            p.setMargins(m, m, m, m);
            host.addView(o, p);
        }
        if (lp != null) host.setLayoutParams(lp);
        return host;
    }

    /** the file's corner flourish: a rounded hook and a dot in a 26x26 box */
    private static class OrnView extends View {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        OrnView(android.content.Context c) {
            super(c);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setColor(Ui.color(c, R.color.gold));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float k = getWidth() / 26f;
            p.setStrokeWidth(1.7f * k);
            path.reset();
            path.moveTo(2 * k, 24 * k);
            path.lineTo(2 * k, 9 * k);
            path.quadTo(2 * k, 2 * k, 9 * k, 2 * k);
            path.lineTo(24 * k, 2 * k);
            cv.drawPath(path, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            cv.drawCircle(7 * k, 7 * k, 1.7f * k, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
        }
    }

    private View head() {
        LinearLayout head = Ui.column(this);
        head.setGravity(Gravity.CENTER);
        Ui.pad(head, this, 16, 4, 16, 0);

        TextView t = Ui.text(this, "مكتبة الأذكار", 36, R.color.header_title, true);
        t.setTypeface(Ui.display(this));
        t.setGravity(Gravity.CENTER);
        head.addView(t);

        TextView s = Ui.text(this, "ذكر يريح القلب ويقربك من الله", 13f,
                R.color.header_sub, false);
        s.setTypeface(Ui.naskh(this));
        s.setGravity(Gravity.CENTER);
        head.addView(s);

        ImageView div = new ImageView(this);
        div.setImageResource(R.drawable.art_divider);
        div.setScaleType(ImageView.ScaleType.FIT_XY);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                Ui.dp(this, 143), Ui.dp(this, 12));
        dp.topMargin = Ui.dp(this, 6);
        head.addView(div, dp);
        return head;
    }

    private View search() {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(Ui.stroked(this, R.color.surface, 22, R.color.gold_edge, 1));
        Ui.pad(box, this, 12, 9, 18, 9);

        // the magnifier sits at the reading edge, the placeholder after it, as his design has them
        ImageView ic = new ImageView(this);
        ic.setImageResource(R.drawable.i3_search);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(this, 21), Ui.dp(this, 21));
        ip.setMargins(0, 0, Ui.dp(this, 12), 0);
        box.addView(ic, ip);

        TextView hint = Ui.text(this, "ابحث في الأذكار...", 15, R.color.text_muted, false);
        hint.setTypeface(Ui.naskh(this));
        hint.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        box.addView(hint, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        box.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarChaptersActivity.class);
            i.putExtra(AdhkarChaptersActivity.EXTRA_SEARCH, true);
            startActivity(i);
        });
        // natural height with a floor: at his bold/larger font a fixed 42dp cut the placeholder
        box.setMinimumHeight(Ui.dp(this, 42));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.bottomMargin = Ui.dp(this, 5);
        box.setLayoutParams(bp);
        return box;
    }

    /** «أذكار اليوم»: today's progress over the morning list, the date, and the fraction ring */
    private View today() {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 14));
        Ui.pad(card, this, 14, 6, 12, 6);

        int total = 0, done = 0;
        Adhkar.Chapter ch = Adhkar.chapter(CH_SABAH_MASAA);
        if (ch != null) {
            for (Adhkar.Dhikr d : ch.items("morning")) {
                total++;
                if (Adhkar.Progress.done(this, "morning", d)) done++;
            }
        }

        RingView ring = new RingView(this);
        ring.setPalette(R.color.gold_soft, R.color.brand);
        int pct = total == 0 ? 0 : Math.round(100f * done / total);
        ring.setCustom(Digits.ar(pct) + "٪", null);
        card.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        LinearLayout words = Ui.column(this);
        TextView t = Ui.text(this, "أذكار اليوم", 17, R.color.header_title, true);
        t.setTypeface(Ui.display(this));
        t.setIncludeFontPadding(false);
        words.addView(t);
        // a bare zero reads as a stray dot on an Arabic screen, so an untouched list says so
        String line = "أنجزت " + Digits.ar(done) + " من " + Digits.ar(total) + " من أذكار الصباح";
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        TextView s = Ui.text(this, line, 11,
                night ? R.color.text_primary : R.color.text_secondary, false);
        s.setTypeface(Ui.naskh(this));
        s.setSingleLine(true);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(s);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        card.addView(words, wp);

        View vline = new View(this);
        vline.setBackgroundColor(Ui.color(this, R.color.divider));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                Math.max(1, Ui.dp(this, 1)), Ui.dp(this, 40));
        card.addView(vline, vlp);

        Calendar k = Calendar.getInstance();
        LinearLayout date = Ui.column(this);
        date.setGravity(Gravity.CENTER);
        TextView w = Ui.text(this, WEEKDAYS[k.get(Calendar.DAY_OF_WEEK) - 1], 13,
                R.color.brand, true);
        w.setTypeface(Ui.naskh(this));
        w.setGravity(Gravity.CENTER);
        date.addView(w);
        TextView d = Ui.text(this, Digits.ar(k.get(Calendar.DAY_OF_MONTH)) + " "
                + MONTHS[k.get(Calendar.MONTH)], 10, R.color.text_muted, false);
        d.setTypeface(Ui.naskh(this));
        d.setGravity(Gravity.CENTER);
        date.addView(d);
        card.addView(date);

        // a floor, not a fixed height: at his bold/larger font the 61dp card cut the «أنجزت …»
        // line and the two-line date under it
        card.setMinimumHeight(Ui.dp(this, 61));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.bottomMargin = Ui.dp(this, 5);
        card.setElevation(Ui.dp(this, 2));
        return ornaments(card, bp);
    }

    /** one row per section: chevron, name, chapter-and-dhikr line, and its own illustration */
    private View rows() {
        LinearLayout box = Ui.column(this);
        box.addView(row("أذكار الصباح", R.drawable.adhkar_tile_sun, CH_SABAH_MASAA, "morning"));
        box.addView(row("أذكار المساء", R.drawable.adhkar_tile_moon, CH_SABAH_MASAA, "evening"));
        box.addView(themeRow("أذكار النوم والاستيقاظ", R.drawable.adhkar_tile_bed, Adhkar.T_SLEEP));
        box.addView(themeRow("أذكار الصلاة", R.drawable.adhkar_tile_mosque, Adhkar.T_PRAYER));
        box.addView(themeRow("الأدعية والأذكار", R.drawable.adhkar_tile_hands, Adhkar.T_DUA));
        box.addView(themeRow("الفضائل والتسبيح", R.drawable.adhkar_tile_beads, null));
        return box;
    }

    private View row(String label, int art, final int chapter, final String filter) {
        int n = 0;
        Adhkar.Chapter ch = Adhkar.chapter(chapter);
        if (ch != null) n = ch.items(filter).size();
        String sub = "الفصل " + Digits.ar(chapter) + " · " + Digits.ar(n) + " ذكرًا";
        return rowShell(label, art, sub, v -> {
            Intent i = new Intent(this, AdhkarListActivity.class);
            i.putExtra(AdhkarListActivity.EXTRA_FILTER, filter);
            i.putExtra(AdhkarListActivity.EXTRA_TITLE, label);
            startActivity(i);
        });
    }

    /** a row that covers every chapter carrying one theme; the last row covers the rest */
    private View themeRow(String label, int art, final String theme) {
        int chapters = 0, cards = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            if (ch.num == CH_SABAH_MASAA) continue;
            String t = Adhkar.themeOf(ch.num);
            boolean mine = theme == null ? !isListed(t) : theme.equals(t);
            if (!mine) continue;
            chapters++;
            cards += ch.items(null).size();
        }
        String sub = Digits.ar(chapters) + " فصلًا · " + Digits.ar(cards) + " ذكرًا";
        return rowShell(label, art, sub, v -> {
            Intent i = new Intent(this, AdhkarChaptersActivity.class);
            if (theme != null) i.putExtra(AdhkarChaptersActivity.EXTRA_THEME, theme);
            else i.putExtra(AdhkarChaptersActivity.EXTRA_REST, true);
            startActivity(i);
        });
    }

    private static boolean isListed(String theme) {
        return Adhkar.T_SLEEP.equals(theme) || Adhkar.T_PRAYER.equals(theme)
                || Adhkar.T_DUA.equals(theme);
    }

    private View rowShell(String label, int art, String sub, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.goldFrame(this, R.color.surface, 12));
        Ui.pad(row, this, 18, 3, 14, 3);
        row.setMinimumHeight(Ui.dp(this, 57));

        ImageView icon = new ImageView(this);
        icon.setImageResource(art);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));

        LinearLayout words = Ui.column(this);
        TextView t = Ui.text(this, label, 15, R.color.text_primary, true);
        t.setTypeface(Ui.naskh(this));
        t.setSingleLine(true);
        t.setAutoSizeTextTypeUniformWithConfiguration(12, 15, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        words.addView(t);
        TextView s = Ui.text(this, sub, 10.5f, R.color.text_secondary, false);
        s.setTypeface(Ui.naskh(this));
        words.addView(s);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        row.addView(words, wp);

        ImageView chev = new ImageView(this);
        chev.setImageResource(R.drawable.ic_back);
        chev.setColorFilter(Ui.color(this, R.color.brand_light), PorterDuff.Mode.SRC_IN);
        row.addView(chev, new LinearLayout.LayoutParams(Ui.dp(this, 13), Ui.dp(this, 13)));

        row.setOnClickListener(click);
        // natural height with a floor: the sub line used to be cut at his bold/larger font
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.bottomMargin = Ui.dp(this, 5);
        row.setElevation(Ui.dp(this, 1.5f));
        return ornaments(row, bp);
    }
}
