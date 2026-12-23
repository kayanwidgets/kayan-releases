package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.elaraby.hadith.R;
import com.elaraby.hadith.ui.Ui;

/**
 * His first shape, a perfect circle: the count, «من X», and a rim of 33 beads that
 * lights up as he counts and is all gold at the goal. The two buttons sit inside the
 * circle so the bubble never stops looking like a disc.
 */
public final class CirclePanelView extends View {

    public interface Listener {
        void onCount();

        void onChangeDhikr();

        void onClose();

        void onDragBy(int dx, int dy);

        void onDragEnd();

        void onResize(float factor);
    }

    private static final int BEADS = 33;

    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint targetInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nameInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnFace = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final Typeface display;
    private final int touchSlop;

    private String countText = "٠";
    private String targetText = "من ٣٣";
    private String dhikrText = "";
    private int filled = 0;
    private boolean done = false;
    private boolean dark = false;
    private Listener listener;

    private final RectF changeRect = new RectF();
    private final RectF cancelRect = new RectF();

    private float downRawX, downRawY, lastRawX, lastRawY;
    private boolean dragging, pinching;
    private float pinchSpan0, pinchWidth0;

    public CirclePanelView(Context c) {
        super(c);
        display = Ui.display(c);
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(display);
        targetInk.setTextAlign(Paint.Align.CENTER);
        targetInk.setTypeface(Typeface.create(Ui.cairo(c), Typeface.BOLD));
        nameInk.setTextAlign(Paint.Align.CENTER);
        nameInk.setTypeface(Typeface.create(Ui.cairo(c), Typeface.BOLD));
        btnInk.setTextAlign(Paint.Align.CENTER);
        btnInk.setTypeface(Typeface.create(Ui.cairo(c), Typeface.BOLD));
        btnEdge.setStyle(Paint.Style.STROKE);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setNight(boolean night) {
        dark = night;
        invalidate();
    }

    public void setState(String dhikr, int count, int target, String countText, String targetText) {
        this.dhikrText = dhikr == null ? "" : dhikr;
        this.countText = countText == null || countText.isEmpty() ? "٠" : countText;
        this.targetText = targetText;
        this.done = target > 0 && count >= target;
        if (count <= 0) filled = 0;
        else if (done) filled = BEADS;
        else {
            int lap = count % BEADS;
            filled = lap == 0 ? BEADS : lap;
        }
        invalidate();
    }

    private float D() {
        return Math.min(getWidth(), getHeight());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float D = Math.min(w, h);
        float R = D / 2f;
        float cx = w / 2f, cy = h / 2f;

        int gold = dark ? 0xFFF2CB55 : 0xFFC9A227;
        int inkColor = dark ? 0xFFF5D98F : 0xFF2B1745;
        int faceColor = dark ? 0xFF261440 : 0xFFFFFAEE;

        // soft drop shadow, then the disc itself: a perfect circle, nothing else
        shade.setShader(new RadialGradient(cx, cy + D * 0.006f, R * 1.04f,
                new int[]{0x66000000, 0x00000000}, new float[]{0.88f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy + D * 0.006f, R * 1.04f, shade);
        shade.setShader(null);
        face.setColor(faceColor);
        canvas.drawCircle(cx, cy, R, face);

        // the beads on the rim, sized so neighbours touch
        float beadR = (float) (Math.PI * R / BEADS * 0.96);
        // one re-solve so the bead sits on the rim the beads themselves leave free
        beadR = (float) (Math.PI * (R - beadR * 1.02f) / BEADS * 0.96);
        float ringR = R - beadR * 1.02f;
        int hi = dark ? 0xFFFFF4C8 : 0xFFFFF9DB;
        int mid = dark ? 0xFFDEB84E : 0xFFE8C45C;
        int edge = dark ? 0xFF8C6418 : 0xFF966C1A;
        int rim = dark ? 0xFF563A0E : 0xFF5E4210;
        Paint beadRim = beadPaint;
        for (int i = 0; i < BEADS; i++) {
            double a = Math.toRadians(-90 + 360.0 * i / BEADS);
            float x = cx + (float) Math.cos(a) * ringR;
            float y = cy + (float) Math.sin(a) * ringR;
            boolean lit = i < filled;
            if (lit) {
                beadPaint.setShader(new RadialGradient(x - beadR * 0.38f, y - beadR * 0.42f,
                        beadR * 1.30f, new int[]{hi, mid, edge},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            } else if (dark) {
                beadPaint.setShader(new RadialGradient(x - beadR * 0.38f, y - beadR * 0.42f,
                        beadR * 1.30f, new int[]{0xFF9668DC, 0xFF6C4AB0, 0xFF3A2068},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            } else {
                beadPaint.setShader(new RadialGradient(x - beadR * 0.38f, y - beadR * 0.42f,
                        beadR * 1.30f, new int[]{0xFFFCF6E2, 0xFFEEE0BA, 0xFFCEB684},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            }
            canvas.drawCircle(x, y, beadR, beadPaint);
            beadPaint.setShader(null);
            gloss.setShader(new RadialGradient(x - beadR * 0.34f, y - beadR * 0.40f,
                    beadR * 0.46f, new int[]{lit ? 0x66FFFFFF : 0x33FFFFFF, 0x00FFFFFF},
                    null, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, beadR, gloss);
        }
        gloss.setShader(null);
        beadRim.setShader(null);

        // the dhikr name, small, inside the top of the circle
        if (!dhikrText.isEmpty()) {
            float ns = D * 0.048f;
            nameInk.setTextSize(ns);
            while (nameInk.measureText(dhikrText) > R * 1.05f && ns > D * 0.020f) {
                ns -= D * 0.002f;
                nameInk.setTextSize(ns);
            }
            nameInk.setColor(inkColor);
            Paint.FontMetrics nf = nameInk.getFontMetrics();
            canvas.drawText(dhikrText, cx, cy - R * 0.60f - (nf.ascent + nf.descent) / 2f, nameInk);
        }

        // the count, then «من X», as one block around the middle
        float size = D * 0.27f;
        ink.setTextSize(size);
        while (ink.measureText(countText) > R * 1.30f && size > D * 0.06f) {
            size -= D * 0.004f;
            ink.setTextSize(size);
        }
        targetInk.setTextSize(D * 0.055f);
        android.graphics.Rect bc = new android.graphics.Rect();
        android.graphics.Rect bt = new android.graphics.Rect();
        ink.getTextBounds(countText, 0, countText.length(), bc);
        targetInk.getTextBounds(targetText, 0, targetText.length(), bt);
        // an empty count draws nothing: «٠» is one dot, and at this size it reads as a
        // stray marker rather than a number
        boolean showCount = !"٠".equals(countText);
        float ch = showCount ? bc.height() : 0f, th = bt.height();
        float gap = D * 0.022f;
        // below this the two buttons would be a couple of dp tall and the «من X» line a
        // smudge: at small sizes the bubble keeps the beads and the count and nothing else
        boolean roomy = D >= Ui.dp(getContext(), 112);
        if (!roomy) { th = 0f; gap = 0f; }
        float block = ch + gap + th;
        float top = cy - block / 2f + R * 0.02f;
        ink.setColor(inkColor);
        if (showCount) canvas.drawText(countText, cx, top - bc.top, ink);
        if (roomy) {
            targetInk.setColor(inkColor);
            canvas.drawText(targetText, cx, top + ch + gap - bt.top, targetInk);
            drawButtons(canvas, cx, cy + R * 0.46f, D, faceColor, gold, inkColor);
        } else {
            changeRect.setEmpty();
            cancelRect.setEmpty();
        }
    }

    private void drawButtons(Canvas canvas, float cx, float top, float D,
                             int faceColor, int gold, int inkColor) {
        btnInk.setTextSize(D * 0.040f);
        float padX = D * 0.035f;
        float h = D * 0.094f;
        float wChange = Math.max(D * 0.17f,
                btnInk.measureText(getContext().getString(R.string.bubble_change_dhikr)) + 2 * padX);
        float wCancel = Math.max(D * 0.135f,
                btnInk.measureText(getContext().getString(R.string.cancel)) + 2 * padX);
        float gap = D * 0.024f;
        float total = wChange + gap + wCancel;
        float right = cx + total / 2f;

        btnFace.setColor(faceColor);
        btnEdge.setColor(gold);
        btnEdge.setStrokeWidth(Math.max(2f, D * 0.0047f));
        btnInk.setColor(inkColor);

        changeRect.set(right - wChange, top, right, top + h);
        cancelRect.set(right - wChange - gap - wCancel, top, right - wChange - gap, top + h);
        for (RectF r : new RectF[]{changeRect, cancelRect}) {
            float rad = r.height() / 2f;
            canvas.drawRoundRect(r, rad, rad, btnFace);
            canvas.drawRoundRect(r, rad, rad, btnEdge);
        }
        Paint.FontMetrics bf = btnInk.getFontMetrics();
        float baseline = top + h / 2f - (bf.ascent + bf.descent) / 2f;
        canvas.drawText(getContext().getString(R.string.bubble_change_dhikr),
                changeRect.centerX(), baseline, btnInk);
        canvas.drawText(getContext().getString(R.string.cancel),
                cancelRect.centerX(), baseline, btnInk);
    }

    private float span(MotionEvent e) {
        if (e.getPointerCount() < 2) return 0f;
        float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1);
        return (float) Math.hypot(dx, dy);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = lastRawX = e.getRawX();
                downRawY = lastRawY = e.getRawY();
                dragging = false;
                pinching = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (e.getPointerCount() >= 2) {
                    pinching = true;
                    pinchSpan0 = span(e);
                    pinchWidth0 = getWidth();
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pinching && e.getPointerCount() >= 2 && pinchSpan0 > 0 && pinchWidth0 > 0) {
                    float f = span(e) / pinchSpan0 * (pinchWidth0 / Math.max(1f, getWidth()));
                    if (listener != null) listener.onResize(f);
                    return true;
                }
                float dx = e.getRawX() - lastRawX, dy = e.getRawY() - lastRawY;
                if (!dragging
                        && Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) > touchSlop) {
                    dragging = true;
                }
                if (dragging) {
                    lastRawX = e.getRawX();
                    lastRawY = e.getRawY();
                    if (listener != null) listener.onDragBy(Math.round(dx), Math.round(dy));
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging && !pinching) {
                    float x = e.getX(), y = e.getY();
                    if (cancelRect.contains(x, y)) {
                        if (listener != null) listener.onClose();
                    } else if (changeRect.contains(x, y)) {
                        if (listener != null) listener.onChangeDhikr();
                    } else {
                        float cx = getWidth() / 2f, cy = getHeight() / 2f;
                        float R = Math.min(getWidth(), getHeight()) / 2f;
                        if (Math.hypot(x - cx, y - cy) <= R && listener != null) {
                            listener.onCount();
                        }
                    }
                } else if (dragging && listener != null) {
                    listener.onDragEnd();
                }
                dragging = false;
                pinching = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging && listener != null) listener.onDragEnd();
                dragging = false;
                pinching = false;
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
