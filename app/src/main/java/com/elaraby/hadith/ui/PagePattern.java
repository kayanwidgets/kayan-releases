package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import com.elaraby.hadith.R;

/**
 * The file's paper: an 84px tile of thin geometry — a square, the same square turned 45° about
 * its centre, a small ring and four corner strokes — repeated behind the page. The file draws it
 * at 3.2% of the brand in the light theme and 4.5% of the gold in the dark one. Decoration only;
 * nothing of it goes over the content.
 */
public final class PagePattern extends Drawable {

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float tile;

    public PagePattern(Context c) {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(c, 0.585f));   // 1px of the file's 672 frame
        line.setColor(Ui.color(c, R.color.pattern_ink));
        tile = Ui.dp(c, 49.1f);                  // the file's 84px tile
    }

    @Override
    public void draw(Canvas cv) {
        Rect b = getBounds();
        for (float x = b.left - tile; x < b.right + tile; x += tile) {
            for (float y = b.top - tile; y < b.bottom + tile; y += tile) {
                cv.save();
                cv.translate(x, y);
                cv.clipRect(0, 0, tile, tile);
                oneTile(cv);
                cv.restore();
            }
        }
    }

    private void oneTile(Canvas cv) {
        float k = tile / 84f;
        cv.drawRect(38 * k, 38 * k, 82 * k, 82 * k, line);
        cv.save();
        cv.rotate(45f, 60 * k, 60 * k);
        cv.drawRect(38 * k, 38 * k, 82 * k, 82 * k, line);
        cv.restore();
        cv.drawCircle(60 * k, 60 * k, 7 * k, line);
        cv.drawLine(0, 60 * k, 20 * k, 60 * k, line);
        cv.drawLine(100 * k, 60 * k, 120 * k, 60 * k, line);
        cv.drawLine(60 * k, 0, 60 * k, 20 * k, line);
        cv.drawLine(60 * k, 100 * k, 60 * k, 120 * k, line);
        cv.drawLine(0, 0, 20 * k, 20 * k, line);
        cv.drawLine(120 * k, 0, 100 * k, 20 * k, line);
        cv.drawLine(0, 120 * k, 20 * k, 100 * k, line);
        cv.drawLine(120 * k, 120 * k, 100 * k, 100 * k, line);
    }

    @Override
    public void setAlpha(int alpha) {
        line.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        line.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
