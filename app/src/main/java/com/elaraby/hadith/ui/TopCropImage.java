package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/** an image whose height comes from a fixed ratio, the art scaled to width and anchored at the top */
public class TopCropImage extends ImageView {

    private final float ratio;
    private final Matrix m = new Matrix();

    public TopCropImage(Context c, float ratio) {
        super(c);
        this.ratio = ratio;
        setScaleType(ScaleType.MATRIX);
    }

    @Override
    protected boolean setFrame(int l, int t, int r, int b) {
        boolean changed = super.setFrame(l, t, r, b);
        Drawable d = getDrawable();
        if (d != null && d.getIntrinsicWidth() > 0) {
            float sx = (float) (r - l) / d.getIntrinsicWidth();
            m.setScale(sx, sx);
            setImageMatrix(m);
        }
        return changed;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, Math.round(w / ratio));
    }
}
