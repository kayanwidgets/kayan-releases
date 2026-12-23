package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** The three marks his set does not cover, drawn at the same weight as the 3D icons. */
public final class Glyph {

    private Glyph() {}

    /** A white tap hand for the big button. */
    public static View tapHand(Context c, final int color) {
        return new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth(), h = getHeight();
                p.setColor(color);
                p.setStyle(Paint.Style.FILL);
                RectF palm = new RectF(w * 0.26f, h * 0.46f, w * 0.74f, h * 0.86f);
                canvas.drawRoundRect(palm, w * 0.14f, w * 0.14f, p);
                RectF finger = new RectF(w * 0.44f, h * 0.20f, w * 0.56f, h * 0.58f);
                canvas.drawRoundRect(finger, w * 0.06f, w * 0.06f, p);
                Path thumb = new Path();
                thumb.moveTo(w * 0.26f, h * 0.58f);
                thumb.quadTo(w * 0.14f, h * 0.52f, w * 0.20f, h * 0.68f);
                thumb.lineTo(w * 0.30f, h * 0.74f);
                thumb.close();
                canvas.drawPath(thumb, p);
                RectF ring = new RectF(w * 0.58f, h * 0.56f, w * 0.80f, h * 0.72f);
                canvas.drawRoundRect(ring, w * 0.08f, w * 0.08f, p);
            }
        };
    }

    /** A bullseye for «تحديد هدف»: gold outer ring, purple ring, gold dot. */
    public static View bullseye(Context c, final int gold, final int purple) {
        return new View(c) {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                float w = getWidth(), h = getHeight();
                float cx = w / 2f, cy = h / 2f;
                float r = Math.min(w, h) / 2f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(r * 0.20f);
                p.setColor(gold);
                canvas.drawCircle(cx, cy, r * 0.86f, p);
                p.setColor(purple);
                canvas.drawCircle(cx, cy, r * 0.56f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(gold);
                canvas.drawCircle(cx, cy, r * 0.26f, p);
            }
        };
    }
}
