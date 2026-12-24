package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.R;

/** Small view kit: spacing, type, rounded surfaces, icons. */
public final class Ui {

    /** A vertical scroll view with no grey thumb: no screen in the file has one. */
    public static ScrollView scroll(android.content.Context c) {
        ScrollView v = new ScrollView(c);
        v.setVerticalScrollBarEnabled(false);
        v.setHorizontalScrollBarEnabled(false);
        return v;
    }


    /** His dome band, drawn at the foot of the page as his mockup has it. */
    public static android.widget.ImageView domeBand(Context c) {
        android.widget.ImageView v = new android.widget.ImageView(c);
        v.setImageResource(R.drawable.adhkar_dome_band);
        v.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        v.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 76)));
        return v;
    }

    /**
     * The page ground with his dome band along the bottom edge, cut from his mockup: the same
     * violet silhouette in both themes, so the page reads as his and not as a flat fill.
     */
    /** his panorama band at the foot of the page, at the height his drawing gives it */
    public static android.widget.ImageView domeBand(Context c, int res, float hDp) {
        android.widget.ImageView v = new android.widget.ImageView(c);
        v.setImageResource(res);
        v.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        v.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, dp(c, hDp)));
        return v;
    }

    public static android.graphics.drawable.Drawable pageWithBand(Context c) {
        android.graphics.drawable.Drawable ground =
                new android.graphics.drawable.ColorDrawable(color(c, R.color.bg));
        android.graphics.drawable.Drawable band =
                c.getResources().getDrawable(R.drawable.adhkar_dome_band, c.getTheme());
        band.setAlpha(235);
        android.graphics.drawable.LayerDrawable ld =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{ground, band});
        ld.setLayerGravity(1, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        return ld;
    }

    private static Typeface cairo, naskh, display, title;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static int color(Context c, int res) {
        return c.getResources().getColor(res, c.getTheme());
    }

    /** the page ground: the file's bg colour with its faint tile over it */
    public static android.graphics.drawable.Drawable paper(Context c) {
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{
                new android.graphics.drawable.ColorDrawable(color(c, R.color.bg)),
                new PagePattern(c)});
    }

    public static Typeface cairo(Context c) {
        if (cairo == null) cairo = c.getResources().getFont(R.font.cairo);
        return cairo;
    }

    /** Naskh reading face; it also carries the honorific ligatures the text uses. */
    /** Cairo at its heaviest weight, for the big display titles. */
    public static Typeface display(Context c) {
        if (display == null) {
            Typeface base = c.getResources().getFont(R.font.cairo);
            display = android.os.Build.VERSION.SDK_INT >= 28
                    ? Typeface.create(base, 900, false) : base;
        }
        return display;
    }

    /** Display face for the app name: Amiri Bold carries the ﷺ ligature. */
    public static Typeface title(Context c) {
        if (title == null) title = c.getResources().getFont(R.font.amiri_bold);
        return title;
    }

    public static Typeface naskh(Context c) {
        if (naskh == null) naskh = c.getResources().getFont(R.font.noto_naskh);
        return naskh;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /**
     * Cairo, the UI face, has no honourific ligatures (ﷺ and the رضي الله عنه family)
     * and the corpus uses them inside chapter titles. Any string carrying one is drawn
     * with the reading face instead, so a title can never show an empty box.
     */
    private static boolean needsReadingFace(CharSequence s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '\uFD3E' && ch <= '\uFDFF') return true;
            if (ch > '\u06FF' && ch != '\u200C' && ch != '\u200D' && ch != '\u200F'
                    && ch != '\u2026' && ch != '\u2013') return true;
        }
        return false;
    }

    public static TextView text(Context c, CharSequence s, float sp, int colorRes, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color(c, colorRes));
        t.setTypeface(needsReadingFace(s) ? naskh(c) : cairo(c));
        if (bold) t.setFontVariationSettings("'wght' 700");
        t.setLineSpacing(dp(c, 4), 1f);
        // Cairo's ح/ج tails sit below the metrics it reports, so at a large font the last line
        // was cut through the glyph; two dp of padding keep the descender inside the view.
        t.setPadding(t.getPaddingLeft(), t.getPaddingTop(), t.getPaddingRight(),
                t.getPaddingBottom() + dp(c, 2));
        // A label must size to its own text, never to the parent's width, or an icon
        // stacked above it in a centred column drifts off the label's centre.
        t.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return t;
    }

    public static TextView title(Context c, CharSequence s) {
        TextView t = text(c, s, 20, R.color.text_primary, true);
        t.setTypeface(naskh(c));
        return t;
    }

    public static TextView section(Context c, CharSequence s) {
        return text(c, s, 16, R.color.text_primary, true);
    }

    public static TextView caption(Context c, CharSequence s) {
        return text(c, s, 12.5f, R.color.text_secondary, false);
    }

    public static GradientDrawable round(Context c, int fillRes, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color(c, fillRes));
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable gradient(Context c, int startRes, int endRes, float radiusDp, boolean vertical) {
        GradientDrawable d = new GradientDrawable(
                vertical ? GradientDrawable.Orientation.TOP_BOTTOM : GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{color(c, startRes), color(c, endRes)});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable gradientRadii(Context c, int startRes, int endRes,
                                                 float topDp, float bottomDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{color(c, startRes), color(c, endRes)});
        float t = dp(c, topDp), b = dp(c, bottomDp);
        d.setCornerRadii(new float[]{t, t, t, t, b, b, b, b});
        return d;
    }

    public static GradientDrawable stroked(Context c, int fillRes, float radiusDp, int strokeRes, float strokeDp) {
        GradientDrawable d = round(c, fillRes, radiusDp);
        d.setStroke(dp(c, strokeDp), color(c, strokeRes));
        return d;
    }

    /** The file's frame: a heavier gold edge outside, a thinner one inset, so it reads as a frame. */
    public static android.graphics.drawable.Drawable goldFrame(Context c, int fillRes, float radiusDp) {
        GradientDrawable outer = round(c, fillRes, radiusDp);
        outer.setStroke(Math.max(1, Math.round(dp(c, 1.2f))), color(c, R.color.gold_edge));
        GradientDrawable inner = new GradientDrawable();
        inner.setColor(0x00000000);
        inner.setCornerRadius(dp(c, Math.max(2, radiusDp - 3)));
        inner.setStroke(1, color(c, R.color.gold_edge_soft));
        android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{outer, inner});
        int in = Math.round(dp(c, 3));
        layers.setLayerInset(1, in, in, in, in);
        return layers;
    }

    public static ImageView icon(Context c, int drawableRes, float sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(drawableRes);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    public static View spacer(Context c, float hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
        return v;
    }

    public static View hspace(Context c, float wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), 1));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1)));
        v.setLayoutParams(p);
        v.setBackgroundColor(color(c, R.color.divider));
        return v;
    }

    public static void pad(View v, Context c, float l, float t, float r, float b) {
        v.setPadding(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
    }

    public static void margin(View v, Context c, float l, float t, float r, float b) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) lp).setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        }
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpWeight(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }
}
