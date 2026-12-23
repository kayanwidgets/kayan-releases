package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import com.elaraby.hadith.ui.Ui;

/**
 * The floating tasbih panel: the whole card that lives over other apps — dhikr name,
 * the bead ring with the count inside and «من X» under it, إيقاف and تصفير, the progress
 * bar with its percentage, the tassel below and the × that closes it from outside.
 * Everything is drawn here, at any size, so one view serves the smallest and the largest.
 */
public final class PanelView extends View {

    public interface Listener {
        void onCount();
        void onPauseToggle();
        void onReset();
        void onClose();
        void onDragBy(int dx, int dy);
        void onDragEnd();
        void onResize(float factor);
    }

    private static final int NIGHT_BG = 0xFF1B0F33;
    private static final int DAY_BG = 0xFFFBF3E2;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface naskh;
    private final Typeface cairo;

    private String dhikr = "";
    private String count = "٠";
    private String target = "";
    private int pct = 0;
    private boolean paused = false;
    private boolean night = true;

    private final RectF card = new RectF();
    private final RectF ringBox = new RectF();
    private final RectF pauseBtn = new RectF();
    private final RectF resetBtn = new RectF();
    private final RectF closeBtn = new RectF();
    private final RectF bar = new RectF();

    private Listener listener;
    private float downX, downY;
    private float pinchSpan;
    private boolean dragging;

    public PanelView(Context c) {
        super(c);
        naskh = Ui.naskh(c);
        cairo = Ui.cairo(c);
        stroke.setStyle(Paint.Style.STROKE);
    }

    public void setListener(Listener l) { listener = l; }

    public void setNight(boolean n) { night = n; invalidate(); }

    public void setState(String dhikrName, String countText, String targetText, int percent, boolean isPaused) {
        dhikr = dhikrName;
        count = countText;
        target = targetText;
        pct = Math.max(0, Math.min(100, percent));
        paused = isPaused;
        invalidate();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        // room for the × above the card's top-right corner and the tassel under it
        float cr = Math.min(w, h) * 0.070f;
        float insetTop = cr * 0.75f;
        float insetRight = cr * 0.75f;
        float tasselH = h * 0.10f;
        card.set(0, insetTop, w - insetRight, h - tasselH);

        float radius = Ui.dp(getContext(), 18);
        int ground = night ? NIGHT_BG : DAY_BG;
        int face = night ? 0xFF2A1547 : 0xFFFFFFFF;
        int ink = night ? 0xFFF3ECFF : 0xFF2B1745;
        int gold = night ? 0xFFF2CB55 : 0xFFC9A227;

        // the card
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, card.bottom,
                night ? new int[]{0xFF3A1F63, 0xFF241040} : new int[]{0xFFFFFFFF, 0xFFF6EBD6},
                null, Shader.TileMode.CLAMP));
        c.drawRoundRect(card, radius, radius, p);
        p.setShader(null);
        stroke.setStrokeWidth(Math.max(2f, w * 0.011f));
        stroke.setColor(gold);
        c.drawRoundRect(card, radius, radius, stroke);

        // the dhikr name, across the top
        float topH = card.height() * 0.135f;
        text.setTypeface(naskh);
        text.setColor(ink);
        text.setTextAlign(Paint.Align.CENTER);
        // the name is one line at any length: shrink it, then cut it, never wrap or spill
        float maxW = card.width() * 0.76f;
        float nameSize = topH * 0.52f;
        text.setTextSize(nameSize);
        String line = dhikr;
        while (nameSize > topH * 0.30f && text.measureText(line) > maxW) {
            nameSize -= topH * 0.02f;
            text.setTextSize(nameSize);
        }
        if (text.measureText(line) > maxW) {
            int n = line.length();
            while (n > 1 && text.measureText(line.substring(0, n) + "\u2026") > maxW) n--;
            line = line.substring(0, n) + "\u2026";
        }
        c.drawText(line, card.centerX(), card.top + topH * 0.66f, text);

        // the bead ring: its width leaves a gutter on each side for the two controls
        float barY = card.bottom - card.height() * 0.13f;
        float ringTop = card.top + topH * 1.02f;
        float ringD = Math.min(card.width() * 0.50f, (barY - card.height() * 0.03f) - ringTop);
        float ringCx = card.centerX();
        float ringCy = ringTop + ((barY - card.height() * 0.04f) - ringTop) / 2f;
        ringBox.set(ringCx - ringD / 2f, ringCy - ringD / 2f, ringCx + ringD / 2f, ringCy + ringD / 2f);
        boolean completeNow = pct >= 100;
        boolean smallPanel = ringD < Ui.dp(getContext(), 140);
        // the pill only where it can sit clear of the beads; elsewhere the ring lights up
        boolean usePill = completeNow && !smallPanel && ringD >= Ui.dp(getContext(), 150);
        drawBeads(c, ringCx, ringCy, ringD / 2f, gold, completeNow && !usePill);

        // the count, «من X» and the completion pill, stacked and centred inside the ring,
        // with the count always the largest of the three
        float innerD = ringD * 0.74f;
        text.setTypeface(naskh);
        text.setColor(ink);
        text.setTextAlign(Paint.Align.CENTER);
        float countSize = innerD * (usePill ? 0.66f : 0.74f);
        text.setTextSize(countSize);
        while (text.measureText(count) > innerD * 1.00f && countSize > innerD * 0.46f) {
            countSize -= innerD * 0.02f;
            text.setTextSize(countSize);
        }
        float labelSize = Math.min(innerD * 0.11f, countSize * 0.22f);
        boolean complete = usePill;
        float pillH = complete ? Math.max(labelSize * 1.40f, innerD * 0.12f) : 0f;
        float gap = innerD * 0.035f;
        // «٠» is a single dot in this face: at ring size it reads as a stray marker, so an
        // empty count draws nothing and «من X» alone says where the lap ends
        boolean showCount = !"٠".equals(count);
        float countH = showCount ? countSize * 0.78f : 0f;
        float labelH = labelSize * 1.15f;
        float total = countH + gap + labelH + (complete ? gap + pillH : 0f);
        float top = ringCy - total / 2f;

        if (showCount) c.drawText(count, ringCx, top + countH * 0.80f, text);

        text.setTextSize(labelSize);
        c.drawText(target, ringCx, top + countH + gap + labelH * 0.80f, text);

        if (complete) {
            float pillW = Math.min(innerD * 0.80f, countSize * 3.4f);
            RectF pill = new RectF(ringCx - pillW / 2f, top + countH + gap + labelH + gap,
                    ringCx + pillW / 2f, top + countH + gap + labelH + gap + pillH);
            p.setStyle(Paint.Style.FILL);
            p.setColor(night ? 0xFFF5D98F : 0xFFE8C766);
            c.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);
            text.setTextSize(pillH * 0.50f);
            text.setTypeface(cairo);
            text.setColor(0xFF3B1E63);
            c.drawText("تم بفضل الله", pill.centerX(), pill.centerY() + pillH * 0.17f, text);
            text.setTypeface(naskh);
            text.setColor(ink);
        }

        // the tassel hangs from the card's bottom edge, fully visible below it
        drawTassel(c, card.centerX(), card.bottom, tasselH, gold);

        // the two controls sit in the gutters, never on the beads
        float gutter = (card.width() - ringD) / 2f;
        float btnW = Math.min(gutter * 0.92f, card.width() * 0.22f);
        float btnH = Math.min(ringD * 0.34f, card.height() * 0.16f);
        float btnY = ringCy - btnH / 2f;
        pauseBtn.set(card.left + (gutter - btnW) / 2f, btnY,
                card.left + (gutter - btnW) / 2f + btnW, btnY + btnH);
        resetBtn.set(card.right - (gutter - btnW) / 2f - btnW, btnY,
                card.right - (gutter - btnW) / 2f, btnY + btnH);
        drawControl(c, pauseBtn, paused ? "استمرار" : "إيقاف",
                paused ? 0xFF6D28D9 : 0xFF4B1E8C, gold, 0xFFFFFFFF);
        drawControl(c, resetBtn, "تصفير", 0xFF4B1E8C, gold, 0xFFFFFFFF);

        // the progress bar and its percentage
        float barH = card.height() * 0.035f;
        float pctW = card.width() * 0.18f;
        bar.set(card.left + card.width() * 0.05f, barY,
                card.right - card.width() * 0.04f - pctW, barY + barH);
        p.setStyle(Paint.Style.FILL);
        p.setColor(night ? 0xFF3B2A5C : 0xFFEADFC6);
        c.drawRoundRect(bar, barH / 2f, barH / 2f, p);
        // the bar fills from the right: this is a right-to-left screen, and a bar that grew
        // from the left would read as running backwards against the digits beside it
        RectF fill = new RectF(bar.right - bar.width() * pct / 100f, bar.top, bar.right, bar.bottom);
        p.setColor(night ? 0xFFB98BF0 : 0xFF6D28D9);
        c.drawRoundRect(fill, barH / 2f, barH / 2f, p);
        text.setTextSize(barH * 1.15f);
        text.setTypeface(cairo);
        text.setColor(ink);
        text.setTextAlign(Paint.Align.RIGHT);
        c.drawText(Digits.ar(pct) + "٪", card.right - card.width() * 0.02f, barY + barH * 0.92f, text);

        // the × on the top corner, outlined, inside the view at every size
        closeBtn.set(card.right - cr, card.top - cr * 0.35f, card.right + cr * 0.55f, card.top + cr * 1.2f);
        drawClose(c, closeBtn.centerX(), closeBtn.centerY(), cr * 0.78f, ground, ink);
    }

    private void drawBeads(Canvas c, float cx, float cy, float r, int gold, boolean lit) {
        int n = 33;
        float beadR = Math.max(2f, r * 0.085f);
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / n;
            float bx = cx + (float) Math.cos(a) * (r - beadR);
            float by = cy + (float) Math.sin(a) * (r - beadR);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(bx - beadR * 0.35f, by - beadR * 0.4f, beadR * 1.6f,
                    lit ? new int[]{0xFFFFF3C4, 0xFFF2CB55, 0xFFB8891B}
                        : new int[]{0xFFB98BF0, 0xFF6D28D9, 0xFF2E0F63},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(bx, by, beadR, p);
            p.setShader(null);
            stroke.setStrokeWidth(Math.max(1f, beadR * 0.22f));
            stroke.setColor(gold);
            c.drawCircle(bx, by, beadR - stroke.getStrokeWidth() / 2f, stroke);
        }
    }

    private void drawControl(Canvas c, RectF box, String label, int fillColor, int gold, int labelColor) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fillColor);
        float rad = Math.min(box.height() / 2f, box.width() / 2f);
        c.drawRoundRect(box, rad, rad, p);
        stroke.setStrokeWidth(Math.max(1.5f, box.height() * 0.05f));
        stroke.setColor(gold);
        c.drawRoundRect(box, rad, rad, stroke);

        // a small mark over the word, drawn as shapes rather than a font character: a symbol
        // glyph that the device's Cairo lacks would land as an empty box on the panel
        float gs = box.height() * 0.30f;
        float gy = box.top + box.height() * 0.33f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF5D98F);
        if (label.equals("تصفير")) {
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1.5f, gs * 0.24f));
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setColor(0xFFF5D98F);
            RectF arc = new RectF(box.centerX() - gs * 0.52f, gy - gs * 0.52f,
                    box.centerX() + gs * 0.52f, gy + gs * 0.52f);
            c.drawArc(arc, 30f, 285f, false, stroke);
            Path head = new Path();
            float ax = arc.right - gs * 0.02f, ay = arc.top + gs * 0.16f;
            head.moveTo(ax - gs * 0.30f, ay - gs * 0.24f);
            head.lineTo(ax + gs * 0.34f, ay - gs * 0.06f);
            head.lineTo(ax - gs * 0.10f, ay + gs * 0.24f);
            head.close();
            c.drawPath(head, p);
            stroke.setStyle(Paint.Style.STROKE);
        } else if (label.equals("استمرار")) {
            Path tri = new Path();
            tri.moveTo(box.centerX() + gs * 0.42f, gy - gs * 0.44f);
            tri.lineTo(box.centerX() + gs * 0.42f, gy + gs * 0.44f);
            tri.lineTo(box.centerX() - gs * 0.38f, gy);
            tri.close();
            c.drawPath(tri, p);
        } else {
            float bw = gs * 0.22f;
            c.drawRoundRect(new RectF(box.centerX() - gs * 0.36f, gy - gs * 0.42f,
                    box.centerX() - gs * 0.36f + bw, gy + gs * 0.42f), bw * 0.4f, bw * 0.4f, p);
            c.drawRoundRect(new RectF(box.centerX() + gs * 0.14f, gy - gs * 0.42f,
                    box.centerX() + gs * 0.14f + bw, gy + gs * 0.42f), bw * 0.4f, bw * 0.4f, p);
        }

        text.setTextSize(box.height() * 0.23f);
        text.setColor(labelColor);
        c.drawText(label, box.centerX(), box.bottom - box.height() * 0.16f, text);
    }

    /** The tassel of the mockup: a gold cap on a short cord, then a skirt of strands. */
    private void drawTassel(Canvas c, float cx, float top, float h, int gold) {
        float capR = h * 0.20f;
        float skirtTop = top + capR * 1.4f;
        float skirtBottom = top + h * 0.96f;
        float halfW = h * 0.42f;

        // the skirt first, so the cap sits on it
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx - halfW, 0, cx + halfW, 0,
                new int[]{0xFF8A6A1F, 0xFFE0B94B, 0xFFC9A227, 0xFF8A6A1F}, null, Shader.TileMode.CLAMP));
        RectF skirt = new RectF(cx - halfW, skirtTop, cx + halfW, skirtBottom);
        c.drawRoundRect(skirt, h * 0.06f, h * 0.06f, p);
        p.setShader(null);
        stroke.setStrokeWidth(Math.max(1f, h * 0.022f));
        stroke.setColor(0xFF6B4A12);
        for (int i = 1; i < 7; i++) {
            float x = skirt.left + skirt.width() * i / 7f;
            c.drawLine(x, skirt.top + skirt.height() * 0.12f, x, skirt.bottom - skirt.height() * 0.05f, stroke);
        }

        // the cap
        p.setShader(new RadialGradient(cx - capR * 0.3f, top + capR * 0.4f, capR * 2.2f,
                new int[]{0xFFFBE9AE, 0xFFE0B94B, 0xFF8A6A1F}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, top + capR, capR, p);
        p.setShader(null);
        stroke.setStrokeWidth(Math.max(1f, capR * 0.22f));
        stroke.setColor(gold);
        c.drawCircle(cx, top + capR, capR - stroke.getStrokeWidth() / 2f, stroke);
    }

    private void drawClose(Canvas c, float cx, float cy, float r, int ground, int ink) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(night ? 0xFF2A1547 : 0xFFFFFFFF);
        c.drawCircle(cx, cy, r, p);
        stroke.setStrokeWidth(Math.max(2f, r * 0.16f));
        stroke.setColor(night ? 0xFFF2CB55 : 0xFF4B1E8C);
        c.drawCircle(cx, cy, r - stroke.getStrokeWidth() / 2f, stroke);
        float k = r * 0.42f;
        c.drawLine(cx - k, cy - k, cx + k, cy + k, stroke);
        c.drawLine(cx + k, cy - k, cx - k, cy + k, stroke);
    }

    // ---------------------------------------------------------------- touch

    private static float span(MotionEvent e) {
        if (e.getPointerCount() < 2) return 0f;
        float dx = e.getX(0) - e.getX(1);
        float dy = e.getY(0) - e.getY(1);
        return (float) Math.hypot(dx, dy);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (e.getPointerCount() >= 2) {
                    pinchSpan = span(e);
                    dragging = true;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (e.getPointerCount() > 1) {
                    float s = span(e);
                    if (pinchSpan > 0f && s > 0f) {
                        float f = s / pinchSpan;
                        if (Math.abs(f - 1f) > 0.008f && listener != null) listener.onResize(f);
                        pinchSpan = s;
                    }
                    dragging = true;
                    return true;
                }
                int dx = Math.round(e.getRawX() - downX);
                int dy = Math.round(e.getRawY() - downY);
                if (Math.abs(dx) > Ui.dp(getContext(), 6) || Math.abs(dy) > Ui.dp(getContext(), 6)) {
                    dragging = true;
                    if (listener != null) listener.onDragBy(dx, dy);
                    downX = e.getRawX();
                    downY = e.getRawY();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging && listener != null) {
                    float x = e.getX(), y = e.getY();
                    if (closeBtn.contains(x, y)) {
                        listener.onClose();
                    } else if (pauseBtn.contains(x, y)) {
                        listener.onPauseToggle();
                    } else if (resetBtn.contains(x, y)) {
                        listener.onReset();
                    } else if (ringBox.contains(x, y)) {
                        listener.onCount();
                    } else {
                        listener.onDragEnd();
                    }
                } else if (listener != null) {
                    listener.onDragEnd();
                }
                dragging = false;
                pinchSpan = 0f;
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                pinchSpan = 0f;
                return true;
        }
        return super.onTouchEvent(e);
    }
}
