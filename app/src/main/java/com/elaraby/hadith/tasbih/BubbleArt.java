package com.elaraby.hadith.tasbih;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Draws the floating bubble in four shapes, all in the app's own bead language. */
public final class BubbleArt {

    public static final int STYLE_RING = 1;
    public static final int STYLE_BEAD = 2;
    public static final int STYLE_CAPSULE_CHEVRON = 3;
    public static final int STYLE_CAPSULE = 4;

    // The floor is set by legibility, not by taste: ١٠٠٠٠ has to read at the
    // smallest size, so the bead never goes below 64dp.
    public static final float MIN_DP = 64f;   // smallest allowed bubble
    public static final float MAX_DP = 84f;   // largest allowed bead; capsules scale from this
    public static final float MIN_CAPSULE_W = 140f;
    public static final float MIN_CAPSULE_H = 58f;

    private BubbleArt() { }

    private static Paint fill() { return new Paint(Paint.ANTI_ALIAS_FLAG); }

    /** Bead: gold rim, deep purple face with a light from the top-left, gloss on top. */
    public static void bead(Canvas c, float cx, float cy, float r, boolean dark) {
        Paint p = fill();
        p.setShader(new RadialGradient(cx - r * 0.35f, cy - r * 0.40f, r * 1.5f,
                new int[]{0xFFB98BF0, 0xFF6D28D9, 0xFF2E0F63},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, r * 0.10f));
        p.setColor(dark ? 0xFFF2CB55 : 0xFFC9A227);
        c.drawCircle(cx, cy, r - p.getStrokeWidth() / 2f, p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - r * 0.32f, cy - r * 0.42f, r * 0.75f,
                new int[]{0x88FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx - r * 0.05f, cy - r * 0.05f, r * 0.9f, p);
    }

    /** The count, sized from the space it is given, never touching the edge. */
    public static void count(Canvas c, float cx, float cy, float boxW, float boxH, String text,
                             Typeface face, boolean gold) {
        Paint p = fill();
        p.setTypeface(face);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(gold ? 0xFFF5D98F : 0xFFFFFFFF);
        float size = boxH * 1.30f;
        while (size > boxH * 0.40f) {
            p.setTextSize(size);
            if (p.measureText(text) <= boxW) break;
            size -= boxH * 0.04f;
        }
        Paint.FontMetrics fm = p.getFontMetrics();
        c.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, p);
    }

    /** The small outlined close badge; returns its centre x/y and radius through the array. */
    public static float[] closeBadge(Canvas c, float left, float top, float diameter, boolean dark) {
        float r = diameter / 2f;
        float cx = left + r, cy = top + r;
        Paint p = fill();
        p.setColor(0xFFFFFFFF);
        p.setAlpha(240);
        c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, r * 0.14f));
        p.setColor(dark ? 0xFF6D28D9 : 0xFF4C1D95);
        c.drawCircle(cx, cy, r - p.getStrokeWidth() / 2f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, r * 0.22f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF2B1745);
        float k = r * 0.38f;
        c.drawLine(cx - k, cy - k, cx + k, cy + k, p);
        c.drawLine(cx + k, cy - k, cx - k, cy + k, p);
        return new float[]{cx, cy, r};
    }

    public static void chevron(Canvas c, float cx, float cy, float r, boolean up) {
        Paint p = fill();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, r * 0.28f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFF5D98F);
        float k = r * 0.7f;
        if (up) {
            c.drawLine(cx - k, cy + k * 0.5f, cx, cy - k * 0.5f, p);
            c.drawLine(cx, cy - k * 0.5f, cx + k, cy + k * 0.5f, p);
        } else {
            c.drawLine(cx - k, cy - k * 0.5f, cx, cy + k * 0.5f, p);
            c.drawLine(cx, cy + k * 0.5f, cx + k, cy - k * 0.5f, p);
        }
    }

    /** Draws one whole bubble of the given style into a w x h box. */
    public static void draw(Canvas c, float w, float h, int style, String text, Typeface face,
                            boolean dark) {
        float min = Math.min(w, h);
        switch (style) {
            case STYLE_RING: {
                float r = min / 2f;
                float cx = w / 2f, cy = h / 2f;
                Paint p = fill();
                p.setColor(0xFF2A1450);
                c.drawCircle(cx, cy, r * 0.80f, p);
                int n = 14;
                float br = r * 0.115f;
                for (int i = 0; i < n; i++) {
                    double a = -Math.PI / 2 + i * 2 * Math.PI / n;
                    bead(c, (float) (cx + Math.cos(a) * r * 0.87f),
                            (float) (cy + Math.sin(a) * r * 0.87f), br, dark);
                }
                count(c, cx, cy, r * 1.30f, r * 0.62f, text, face, true);
                break;
            }
            case STYLE_BEAD: {
                float r = min / 2f;
                bead(c, w / 2f, h / 2f, r * 0.94f, dark);
                count(c, w / 2f, h / 2f, r * 1.46f, r * 0.62f, text, face, true);
                break;
            }
            case STYLE_CAPSULE_CHEVRON:
            case STYLE_CAPSULE: {
                float rr = h / 2f;
                Paint p = fill();
                p.setShader(new RadialGradient(w * 0.3f, h * 0.2f, w * 0.9f,
                        new int[]{0xFF8B5CD6, 0xFF4C1D95, 0xFF2E0F63},
                        new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
                RectF box = new RectF(0, 0, w, h);
                c.drawRoundRect(box, rr, rr, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(2f, h * 0.055f));
                p.setColor(dark ? 0xFFF2CB55 : 0xFFC9A227);
                c.drawRoundRect(new RectF(p.getStrokeWidth() / 2f, p.getStrokeWidth() / 2f,
                        w - p.getStrokeWidth() / 2f, h - p.getStrokeWidth() / 2f), rr, rr, p);
                // a bead at the leading (right in RTL) end
                float br = h * 0.30f;
                float bx = w - rr;
                bead(c, bx, h / 2f, br, dark);
                boolean chev = style == STYLE_CAPSULE_CHEVRON;
                float textRight = chev ? w - rr * 1.9f : w - rr * 0.75f;
                float textCx = (rr * 0.55f + textRight) / 2f;
                count(c, textCx, h / 2f, Math.abs(textRight - rr * 0.55f) * 0.9f, h * 0.58f,
                        text, face, true);
                if (chev) chevron(c, w - rr * 0.85f, h / 2f, h * 0.16f, true);
                break;
            }
            default:
                break;
        }
    }
}
