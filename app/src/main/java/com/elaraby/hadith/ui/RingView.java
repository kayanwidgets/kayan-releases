package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import com.elaraby.hadith.R;
import com.elaraby.hadith.tasbih.Digits;

/**
 * The day's ring: an arc for what is done, a track for what is left, and the two numbers
 * inside it. Both numbers are real counts from the dataset and today's taps, never a
 * rounded or guessed figure.
 */
public class RingView extends View {

    private int done;
    private int total;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    public RingView(Context c) {
        super(c);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(Ui.color(c, R.color.divider));
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(Ui.color(c, R.color.gold));
        Typeface tf = Ui.cairo(c);
        num.setTypeface(Typeface.create(tf, Typeface.BOLD));
        num.setColor(Ui.color(c, R.color.text_primary));
        small.setTypeface(tf);
        small.setColor(Ui.color(c, R.color.text_muted));
        num.setTextAlign(Paint.Align.CENTER);
        small.setTextAlign(Paint.Align.CENTER);
    }

    private String bigText;
    private String subText;

    /** for records the book gives no count: the ring says the word, not an invented target */
    public void setCustom(String big, String sub) {
        bigText = big;
        subText = sub;
        invalidate();
    }

    public void set(int done, int total) {
        bigText = null;
        subText = null;
        this.done = Math.max(0, done);
        this.total = Math.max(0, total);
        invalidate();
    }

    /** the mockup's arc: gold into purple, clockwise from the top */
    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        arc.setShader(new android.graphics.SweepGradient(w / 2f, h / 2f,
                new int[]{Ui.color(getContext(), R.color.gold),
                        Ui.color(getContext(), R.color.brand),
                        Ui.color(getContext(), R.color.gold)},
                new float[]{0f, 0.5f, 1f}));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        int size = Math.min(w, h);
        float stroke = Math.max(3f, size * 0.075f);
        track.setStrokeWidth(stroke);
        arc.setStrokeWidth(stroke);
        float pad = stroke / 2f + 1f;
        box.set((w - size) / 2f + pad, (h - size) / 2f + pad,
                (w + size) / 2f - pad, (h + size) / 2f - pad);
        canvas.drawArc(box, 0f, 360f, false, track);
        float sweep = total <= 0 ? 0f : 360f * Math.min(1f, done / (float) total);
        // clockwise from the top, so a full day closes on itself
        if (sweep > 0f) canvas.drawArc(box, -90f, sweep, false, arc);

        num.setTextSize(size * 0.36f);
        small.setTextSize(size * 0.16f);
        float cx = w / 2f, cy = h / 2f;
        if (bigText != null) {
            // «تم» for a dhikr the book gives no count for
            canvas.drawText(bigText, cx, cy + num.getTextSize() * 0.18f, num);
            if (subText != null && !subText.isEmpty()) {
                canvas.drawText(subText, cx, cy + num.getTextSize() * 0.72f, small);
            }
            return;
        }
        // one line, «٣ من ٣٣»: a lone Arabic-Indic zero is a dot, and a dot alone in a ring reads
        // as a missing glyph rather than as a count
        num.setTextSize(size * 0.21f);
        canvas.drawText(Digits.ar(done) + " من " + Digits.ar(total), cx,
                cy + num.getTextSize() * 0.34f, num);
    }
}
