package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import com.elaraby.hadith.ui.Ui;

/** The floating bead: gold rim, deep purple face, the count inside. */
public final class BubbleView extends View {

    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String label = "٠";
    private boolean showCount = true;
    private int faceColor = 0xFF4B1E8C;

    public BubbleView(Context c) {
        super(c);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Ui.dp(c, 3));
        rim.setColor(0xFFE3B93F);
        face.setStyle(Paint.Style.FILL);
        ink.setColor(Color.WHITE);
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.create(Ui.naskh(c), Typeface.BOLD));
        ink.setFakeBoldText(true);
    }

    public void setFaceColor(int color) {
        faceColor = color;
        invalidate();
    }

    public void setShowCount(boolean show) {
        showCount = show;
        invalidate();
    }

    public void setLabel(String text) {
        label = text;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) / 2f - rim.getStrokeWidth();
        float cx = w / 2f, cy = h / 2f;
        face.setColor(faceColor);
        canvas.drawCircle(cx, cy, r, face);
        canvas.drawCircle(cx, cy, r - rim.getStrokeWidth() / 2f, rim);
        if (showCount && !label.isEmpty()) {
            ink.setTextSize(r * 0.95f);
            Paint.FontMetrics fm = ink.getFontMetrics();
            float baseline = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, cx, baseline, ink);
        }
    }
}
