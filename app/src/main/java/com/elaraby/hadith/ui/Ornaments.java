package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * The mockup's shapes, drawn: the mihrab arch panel with its double gold edge, the ornament
 * rule under the hero, and the thin gold ring around a thumbnail. Drawing them keeps them sharp
 * at every size and lets them take the theme's colours instead of being baked into an image.
 */
public final class Ornaments {

    private Ornaments() {}

    /** A mihrab arch: straight sides, a curved crown meeting at the top, double gold edge. */
    public static final class Arch extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Path innerPath = new Path();

        public Arch(int fillColor, int edgeColor) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(fillColor);
            edge.setStyle(Paint.Style.STROKE);
            edge.setColor(edgeColor);
            inner.setStyle(Paint.Style.STROKE);
            inner.setColor(edgeColor);
            inner.setAlpha(150);
        }

        private static void shape(Path p, RectF r) {
            float w = r.width(), h = r.height();
            p.reset();
            p.moveTo(r.left, r.bottom);
            p.lineTo(r.left, r.top + h * 0.46f);
            p.cubicTo(r.left, r.top + h * 0.16f, r.left + w * 0.26f, r.top,
                    r.left + w * 0.5f, r.top);
            p.cubicTo(r.left + w * 0.74f, r.top, r.right, r.top + h * 0.16f,
                    r.right, r.top + h * 0.46f);
            p.lineTo(r.right, r.bottom);
            p.close();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            RectF r = new RectF(b.left + 1, b.top + 1, b.right - 1, b.bottom - 1);
            edge.setStrokeWidth(Math.max(2f, b.width() * 0.006f));
            inner.setStrokeWidth(Math.max(1f, b.width() * 0.003f));
            shape(path, r);
            canvas.drawPath(path, fill);
            canvas.drawPath(path, edge);
            RectF inset = new RectF(r.left + b.width() * 0.022f, r.top + b.width() * 0.022f,
                    r.right - b.width() * 0.022f, r.bottom - b.width() * 0.022f);
            shape(innerPath, inset);
            canvas.drawPath(innerPath, inner);
        }

        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** The thin gold rule with a diamond at its middle, under the hero photo. */
    public static final class Rule extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public Rule(int color) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float cy = b.exactCenterY();
            float cx = b.exactCenterX();
            float d = Math.min(b.height(), b.width()) * 0.32f;
            p.setStrokeWidth(Math.max(1f, b.height() * 0.07f));
            canvas.drawLine(b.left, cy, cx - d * 2f, cy, p);
            canvas.drawLine(cx + d * 2f, cy, b.right, cy, p);
            path.reset();
            path.moveTo(cx, cy - d);
            path.lineTo(cx + d, cy);
            path.lineTo(cx, cy + d);
            path.lineTo(cx - d, cy);
            path.close();
            p.setStyle(Paint.Style.STROKE);
            canvas.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(70);
            canvas.drawPath(path, p);
        }

        @Override public void setAlpha(int alpha) { p.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** A gold ring for a round thumbnail. */
    public static Drawable ring(Context c, int colorRes) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setStroke(Math.max(2, Ui.dp(c, 1.6f)), Ui.color(c, colorRes));
        g.setColor(Color.TRANSPARENT);
        return g;
    }
}
