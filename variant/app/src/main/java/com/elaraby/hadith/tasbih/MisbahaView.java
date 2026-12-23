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
import android.view.ViewConfiguration;

import com.elaraby.hadith.R;
import com.elaraby.hadith.ui.Ui;

/**
 * The floating tasbih drawn as his misbaha: a loop of gold beads on a purple cord, the
 * imam and the tassel hanging from the gap, the count inside the loop, and the two
 * buttons he asked for under the tassel. Every measurement is the approved render's,
 * in design dp, scaled to whatever width the window is given.
 */
public final class MisbahaView extends View {

    public interface Listener {
        void onCount();

        void onChangeDhikr();

        void onClose();

        void onDragBy(int dx, int dy);

        void onDragEnd();

        void onResize(float factor);
    }

    /** the approved render, in dp */
    public static final float DW = 139.2f;
    public static final float DH = 215.5f;

    private static final int BEADS = 33;
    private static final float GAP_DEG = 17f;      // the opening the imam hangs from
    private static final float TASSEL_GAP = 14f;   // clear air between the tassel and the buttons
    private static final float BTN_H = 30f;
    private static final float BTN_PAD_X = 12f;
    private static final float BTN_GAP = 8f;
    private static final float BTN_TEXT = 11f;

    private final Paint beadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beadRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gloss = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cordDark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint goldEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thread = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnFace = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint btnInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path cordPath = new Path();
    private final RectF rect = new RectF();

    private final Typeface display;
    private final int touchSlop;

    private String countText = "٠";
    private boolean dark = false;
    private Listener listener;

    private final RectF changeRect = new RectF();
    private final RectF cancelRect = new RectF();

    private float downRawX, downRawY, lastRawX, lastRawY;
    private boolean dragging, pinching;
    private float pinchSpan0, pinchWidth0;

    public MisbahaView(Context c) {
        super(c);
        display = Ui.display(c);
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        cordPaint.setStyle(Paint.Style.STROKE);
        cordPaint.setStrokeCap(Paint.Cap.ROUND);
        cordPaint.setStrokeJoin(Paint.Join.ROUND);
        cordDark.setStyle(Paint.Style.STROKE);
        cordDark.setStrokeCap(Paint.Cap.ROUND);
        cordDark.setStrokeJoin(Paint.Join.ROUND);
        goldPaint.setStyle(Paint.Style.FILL);
        goldEdge.setStyle(Paint.Style.STROKE);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(display);
        btnInk.setTextAlign(Paint.Align.CENTER);
        btnInk.setTypeface(Typeface.create(Ui.cairo(c), Typeface.BOLD));
        btnEdge.setStyle(Paint.Style.STROKE);
        thread.setStyle(Paint.Style.STROKE);
        thread.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setNight(boolean night) {
        dark = night;
        invalidate();
    }

    public void setCount(String text) {
        countText = text == null || text.isEmpty() ? "٠" : text;
        invalidate();
    }

    private float k() {
        return getWidth() / DW;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        if (w <= 0) return;
        float k = w / DW;

        float beadR = (float) (Math.PI * (60f * k) / BEADS * 0.88);
        float pad = beadR * 1.9f;
        float R = 60f * k;
        float cx = w / 2f;
        float cy = R + pad;
        float discR = R + pad;

        int gold = dark ? 0xFFF2CB55 : 0xFFC9A227;
        int inkColor = dark ? 0xFFF5D98F : 0xFF2B1745;
        int faceColor = dark ? 0xFF261440 : 0xFFFFFAEE;
        int cordColor = dark ? 0xFF3A1F63 : 0xFF4B1E8C;
        int cordDarkColor = dark ? 0xFF1C0E34 : 0xFF280E54;

        // the plate the beads sit on, so the count reads over any app
        shade.setShader(new RadialGradient(cx, cy + 2f * k, discR * 1.06f,
                new int[]{0x66000000, 0x00000000}, new float[]{0.86f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy + 2f * k, discR * 1.06f, shade);
        shade.setShader(null);
        face.setColor(faceColor);
        canvas.drawCircle(cx, cy, discR, face);

        // the bead positions: an arc left open at the bottom for the imam
        int n = BEADS;
        float[] xs = new float[n], ys = new float[n];
        float start = 90f + GAP_DEG, end = 90f + 360f - GAP_DEG;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(start + (end - start) * i / (n - 1.0));
            xs[i] = cx + (float) Math.cos(a) * R;
            ys[i] = cy + (float) Math.sin(a) * R;
        }

        // cord: the loop, then the two ends running down into the imam
        float imamX = cx;
        float imamY = cy + R + beadR * 0.4f;
        float cordW = beadR * 0.50f;
        float imamW = beadR * 1.7f, imamH = beadR * 3.6f;
        cordPath.reset();
        cordPath.moveTo(xs[0], ys[0]);
        for (int i = 1; i < n; i++) cordPath.lineTo(xs[i], ys[i]);
        cordPath.moveTo(xs[0], ys[0]);
        cordPath.quadTo((xs[0] + cx) / 2f, ys[0] + beadR, imamX, imamY);
        cordPath.moveTo(xs[n - 1], ys[n - 1]);
        cordPath.quadTo((xs[n - 1] + cx) / 2f, ys[n - 1] + beadR, imamX, imamY);
        cordDark.setColor(cordDarkColor);
        cordDark.setStrokeWidth(cordW * 1.45f);
        canvas.drawPath(cordPath, cordDark);
        cordPaint.setColor(cordColor);
        cordPaint.setStrokeWidth(cordW);
        canvas.drawPath(cordPath, cordPaint);

        // the beads
        int hi = dark ? 0xFFFFF4C8 : 0xFFFFF9DB;
        int mid = dark ? 0xFFDEB84E : 0xFFE8C45C;
        int edge = dark ? 0xFF8C6418 : 0xFF966C1A;
        int rim = dark ? 0xFF563A0E : 0xFF5E4210;
        beadRim.setStyle(Paint.Style.STROKE);
        beadRim.setColor(rim);
        beadRim.setStrokeWidth(Math.max(1f, beadR * 0.16f));
        for (int i = 0; i < n; i++) {
            float x = xs[i], y = ys[i];
            beadPaint.setShader(new RadialGradient(x - beadR * 0.38f, y - beadR * 0.42f,
                    beadR * 1.30f, new int[]{hi, mid, edge},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, beadR, beadPaint);
            beadPaint.setShader(null);
            canvas.drawCircle(x, y, beadR, beadRim);
            gloss.setShader(new RadialGradient(x - beadR * 0.34f, y - beadR * 0.40f,
                    beadR * 0.46f, new int[]{0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, beadR, gloss);
        }
        gloss.setShader(null);

        // the imam: an elongated gold separator with ribs
        rect.set(imamX - imamW / 2f, imamY, imamX + imamW / 2f, imamY + imamH);
        goldPaint.setShader(new LinearGradient(rect.left, 0, rect.right, 0,
                new int[]{0xFFE2BC54, 0xFFFFF6CD, 0xFFE2BC54, 0xFF926818},
                new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, imamW * 0.42f, imamW * 0.42f, goldPaint);
        goldPaint.setShader(null);
        goldEdge.setColor(rim);
        goldEdge.setStrokeWidth(Math.max(1f, beadR * 0.14f));
        canvas.drawRoundRect(rect, imamW * 0.42f, imamW * 0.42f, goldEdge);
        goldEdge.setColor(0xFF704E14);
        goldEdge.setStrokeWidth(Math.max(1f, imamW * 0.045f));
        for (float f : new float[]{0.34f, 0.50f, 0.66f}) {
            float y = imamY + imamH * f;
            canvas.drawLine(imamX - imamW * 0.40f, y, imamX + imamW * 0.40f, y, goldEdge);
        }

        // the tassel: a gold cap, then the skirt of threads
        float tasselTop = imamY + imamH - 2f * k;
        float tasselW = imamW * 1.7f;
        float tasselLen = beadR * 3.9f;
        float capH = tasselLen * 0.16f;
        rect.set(imamX - tasselW * 0.26f, tasselTop, imamX + tasselW * 0.26f, tasselTop + capH);
        goldPaint.setColor(0xFFD6AE4A);
        canvas.drawRoundRect(rect, tasselW * 0.10f, tasselW * 0.10f, goldPaint);
        goldEdge.setColor(0xFF704E14);
        goldEdge.setStrokeWidth(Math.max(1f, k * 1.1f));
        canvas.drawRoundRect(rect, tasselW * 0.10f, tasselW * 0.10f, goldEdge);
        float band = tasselTop + capH;
        rect.set(imamX - tasselW * 0.30f, band, imamX + tasselW * 0.30f, band + capH * 0.34f);
        goldPaint.setColor(0xFFC69C3E);
        canvas.drawRoundRect(rect, tasselW * 0.06f, tasselW * 0.06f, goldPaint);
        canvas.drawRoundRect(rect, tasselW * 0.06f, tasselW * 0.06f, goldEdge);
        float threadsTop = band + capH * 0.34f;
        float threadsBottom = tasselTop + tasselLen;
        thread.setStrokeWidth(Math.max(1.5f, tasselW * 0.040f));
        for (int i = 0; i < 26; i++) {
            float f = i / 25f;
            float x0 = imamX - tasselW * 0.24f + tasselW * 0.48f * f;
            float x1 = imamX - tasselW * 0.42f + tasselW * 0.84f * f;
            thread.setColor(i % 2 == 0 ? 0xFF6D28D9 : 0xFF4B1E8C);
            canvas.drawLine(x0, threadsTop, x1, threadsBottom, thread);
        }
        goldEdge.setColor(0xFF966C1A);
        goldEdge.setStrokeWidth(Math.max(1.2f, tasselW * 0.05f));
        canvas.drawLine(imamX - tasselW * 0.26f, threadsTop, imamX + tasselW * 0.26f, threadsTop, goldEdge);

        // the count inside the loop
        float size = R * 0.92f;
        ink.setTypeface(display);
        ink.setColor(inkColor);
        ink.setTextSize(size);
        while (ink.measureText(countText) > R * 1.35f && size > 8f) {
            size -= Math.max(0.5f, k * 0.5f);
            ink.setTextSize(size);
        }
        Paint.FontMetrics fm = ink.getFontMetrics();
        canvas.drawText(countText, cx, cy + R * 0.02f - (fm.ascent + fm.descent) / 2f, ink);

        drawButtons(canvas, cx, tasselTop + tasselLen + TASSEL_GAP * k, k, faceColor, gold, inkColor);
    }

    /** The two buttons he asked for: تغيير الذكر and إلغاء, each sized to its own words. */
    private void drawButtons(Canvas canvas, float cx, float top, float k,
                             int faceColor, int gold, int inkColor) {
        btnInk.setTextSize(BTN_TEXT * k);
        float padX = BTN_PAD_X * k;
        float h = BTN_H * k;
        float wChange = Math.max(58f * k, btnInk.measureText(getContext().getString(R.string.bubble_change_dhikr)) + 2 * padX);
        float wCancel = Math.max(46f * k, btnInk.measureText(getContext().getString(R.string.cancel)) + 2 * padX);
        float gap = BTN_GAP * k;
        float total = wChange + gap + wCancel;
        float right = cx + total / 2f;

        btnFace.setColor(faceColor);
        btnEdge.setColor(gold);
        btnEdge.setStrokeWidth(Math.max(2f, 1.6f * k));
        btnInk.setColor(inkColor);

        changeRect.set(right - wChange, top, right, top + h);
        cancelRect.set(right - wChange - gap - wCancel, top, right - wChange - gap, top + h);

        for (RectF r : new RectF[]{changeRect, cancelRect}) {
            float rad = r.height() / 2f;
            canvas.drawRoundRect(r, rad, rad, btnFace);
            canvas.drawRoundRect(r, rad, rad, btnEdge);
        }
        Paint.FontMetrics fm = btnInk.getFontMetrics();
        float baseline = top + h / 2f - (fm.ascent + fm.descent) / 2f;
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
                if (!dragging) {
                    if (Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) > touchSlop) {
                        dragging = true;
                    }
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
                        float cx = getWidth() / 2f;
                        float R = 60f * k();
                        float cy = R + (float) (Math.PI * R / BEADS * 0.88) * 1.9f;
                        if (Math.hypot(x - cx, y - cy) <= R * 1.08f && listener != null) {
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
