package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * His misbaha: one strand of glossy purple beads with gold rims, evenly spaced so
 * they touch, three larger gold separators, and a tassel off the lower right.
 */
public final class BeadRing extends View {

    private final Paint bead = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tassel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path strands = new Path();

    private Bitmap tasselArt;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String countText = "٠";
    private String targetText = "من ٣٣";
    private boolean mark = false;

    private int beads = 33;
    private int filled = 0;       // beads lit up to the current position
    private boolean done = false; // the goal itself is reached
    private boolean dark = false;

    public BeadRing(Context c) {
        super(c);
        tasselArt = BitmapFactory.decodeResource(c.getResources(), com.elaraby.hadith.R.drawable.art_tassel);
        ink.setTypeface(Typeface.create(com.elaraby.hadith.ui.Ui.naskh(c), Typeface.BOLD));
        ink.setTextAlign(Paint.Align.CENTER);
        markInk.setTypeface(Typeface.create(com.elaraby.hadith.ui.Ui.naskh(c), Typeface.BOLD));
        markInk.setTextAlign(Paint.Align.CENTER);
        rim.setStyle(Paint.Style.STROKE);
        gloss.setColor(0x99FFFFFF);
    }

    public void setDark(boolean dark) {
        this.dark = dark;
        invalidate();
    }

    /**
     * Puts the ring where the count actually is: one bead per count in the direction the
     * beads read; a goal longer than the strand is one lap at a time, and only the goal
     * itself lights the whole ring.
     */
    public void setState(int beads, int count, int target, String countText, String targetText) {
        this.countText = countText;
        this.targetText = targetText;
        this.mark = target > 0 && count >= target;
        setState(beads, count, target);
    }

    public void setState(int beads, int count, int target) {
        this.beads = Math.max(3, beads);
        // the goal is a marker, not a ceiling: the ring fills for that one lap and then laps again
        this.done = target > 0 && count == target;
        if (count <= 0) {
            this.filled = 0;
        } else if (this.done) {
            this.filled = this.beads;
        } else {
            int lap = count % this.beads;
            this.filled = lap == 0 ? this.beads : lap;
        }
        invalidate();
    }

    private int goldColor() {
        return dark ? 0xFFF2CB55 : 0xFFC9A227;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // always a circle: the ring takes the smaller of the two sides, so a
        // short slot can never squash it into an ellipse
        float w = Math.min(getWidth(), getHeight());
        float cx = getWidth() / 2f;
        float radius = w / 2f - dp(34);
        float cy = dp(34) + radius;
        // beads sized from the circumference so neighbours touch
        float beadR = (float) (Math.PI * radius / beads) * 0.96f;
        float sepR = beadR * 1.28f;
        rim.setColor(goldColor());
        rim.setStrokeWidth(Math.max(1.6f, beadR * 0.20f));

        // tassel: his own cropped artwork, hung off the lower right of the strand
        if (tasselArt != null) {
            double ta = Math.toRadians(52);
            float tx = cx + (float) Math.cos(ta) * radius;
            float ty = cy + (float) Math.sin(ta) * radius;
            float hT = dp(96);
            float s = hT / tasselArt.getHeight();
            Matrix m = new Matrix();
            m.postTranslate(-tasselArt.getWidth() / 2f, -dp(2));
            m.postScale(s, s);
            m.postRotate(11f);
            m.postTranslate(tx, ty);
            canvas.drawBitmap(tasselArt, m, artPaint);
        }

        for (int i = 0; i < beads; i++) {
            double a = -Math.PI / 2 + (2 * Math.PI * i) / beads;
            float x = cx + (float) Math.cos(a) * radius;
            float y = cy + (float) Math.sin(a) * radius;
            boolean separator = i % 11 == 10;
            float r = separator ? sepR : beadR;
            boolean on = i < filled;
            boolean current = !done && !separator && i == filled - 1;

            if (separator) {
                bead.setShader(null);
                bead.setColor(goldColor());
                canvas.drawCircle(x, y, r, bead);
                gloss.setShader(new RadialGradient(x - r * 0.3f, y - r * 0.35f, r * 1.2f,
                        new int[]{0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
                canvas.drawCircle(x, y, r, gloss);
                continue;
            }

            if (current) {
                halo.setColor(dark ? 0x66F2CB55 : 0x55C9A227);
                canvas.drawCircle(x, y, r * 1.85f, halo);
            }
            bead.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.40f, r * 1.5f,
                    new int[]{current || done ? 0xFFFFE9A8 : (on ? 0xFFB98BF0 : 0xFF8B5CD6),
                            current || done ? 0xFFE0A82A : (on ? 0xFF6D28D9 : 0xFF4C1D95),
                            0xFF2E0F63},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, r, bead);
            bead.setShader(null);
            canvas.drawCircle(x, y, r, rim);
            gloss.setShader(new RadialGradient(x - r * 0.32f, y - r * 0.42f, r * 0.75f,
                    new int[]{0xBBFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, r, gloss);
        }
        gloss.setShader(null);
        drawNumbers(canvas, cx, cy, radius, beadR);
        if (done) {
            halo.setStyle(Paint.Style.STROKE);
            halo.setStrokeWidth(dp(6));
            halo.setColor(dark ? 0x77F2CB55 : 0x66C9A227);
            canvas.drawCircle(cx, cy, radius + sepR * 0.9f, halo);
            halo.setStyle(Paint.Style.FILL);
        }
    }

    /** The count, the goal and the completion mark as one block, sized so the whole block fits
     *  inside the ring's inner circle with a clear margin. Nothing may touch the beads. */
    private void drawNumbers(Canvas canvas, float cx, float cy, float radius, float beadR) {
        float innerR = Math.max(dp(30), radius - beadR * 1.75f);
        float safeW = innerR * 1.70f;   // 85% of the inner diameter, both axes
        float safeH = innerR * 1.70f;

        float k = 1f;
        float countSize = 0, targetSize = 0, markSize = 0, gap = 0;
        android.graphics.Rect bCount = new android.graphics.Rect();
        android.graphics.Rect bTarget = new android.graphics.Rect();
        String markText = "تم بفضل الله";
        for (int iter = 0; iter < 8; iter++) {
            countSize = innerR * 1.02f * k;
            targetSize = innerR * 0.25f * k;
            markSize = innerR * 0.16f * k;
            gap = innerR * 0.115f * k;
            ink.setTextSize(countSize);
            ink.getTextBounds(countText, 0, countText.length(), bCount);
            ink.setTextSize(targetSize);
            ink.getTextBounds(targetText, 0, targetText.length(), bTarget);
            float hCount = bCount.height(), hTarget = bTarget.height();
            float markH = mark ? markSize * 1.85f : 0f;
            float markW = mark ? measure(markText, markSize) + markSize * 1.6f : 0f;
            float totalH = hCount + gap + hTarget + (mark ? gap + markH : 0f);
            float maxW = Math.max(Math.max(bCount.width(), bTarget.width()), markW);
            if (totalH <= safeH && maxW <= safeW) break;
            float f = Math.min(safeH / totalH, maxW <= 0 ? 1f : safeW / maxW);
            k *= Math.max(0.5f, f * 0.98f);
        }

        float hCount = bCount.height(), hTarget = bTarget.height();
        float markH = mark ? markSize * 1.85f : 0f;
        float total = hCount + gap + hTarget + (mark ? gap + markH : 0f);
        float y = cy - total / 2f;

        int inkColor = dark ? 0xFFF5D98F : 0xFF2B1745;
        ink.setColor(inkColor);
        ink.setTextSize(countSize);
        // A lone Arabic-Indic zero at this size is a geometric square in both faces
        // (Naskh draws it as a diamond), so an empty count draws nothing: the strand is
        // still full and «من ٣٣» underneath says where the lap ends.
        if (countText != null && !countText.isEmpty()) {
            canvas.drawText(countText, cx, y - bCount.top, ink);
        }
        y += hCount + gap;
        ink.setTextSize(targetSize);
        if (targetText != null && !targetText.isEmpty()) {
            canvas.drawText(targetText, cx, y - bTarget.top, ink);
        }
        y += hTarget;

        if (mark) {
            y += gap;
            float w = measure(markText, markSize) + markSize * 1.6f;
            float cyMark = y + markH / 2f;
            markBg.setColor(0xFFEFDFB0);
            android.graphics.RectF r = new android.graphics.RectF(cx - w / 2f, cyMark - markH / 2f,
                    cx + w / 2f, cyMark + markH / 2f);
            canvas.drawRoundRect(r, markH / 2f, markH / 2f, markBg);
            markInk.setColor(0xFF2B1745);
            markInk.setTextSize(markSize);
            Paint.FontMetrics mf = markInk.getFontMetrics();
            canvas.drawText(markText, cx, cyMark - (mf.ascent + mf.descent) / 2f, markInk);
        }
    }

    private float measure(String s, float size) {
        ink.setTextSize(size);
        return ink.measureText(s);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
