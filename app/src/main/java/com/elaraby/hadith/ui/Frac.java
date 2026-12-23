package com.elaraby.hadith.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

/** A frame that places children by fractions of its own box, so every screen size lands the same. */
public class Frac extends FrameLayout {

    private final List<float[]> rects = new ArrayList<>();

    public Frac(Context c) { super(c); }

    public void addFull(View v) {
        super.addView(v, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void add(View v, float[] r) {
        rects.add(r);
        super.addView(v);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        setMeasuredDimension(w, h);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (i == 0) {
                child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
            } else {
                float[] r = rects.get(i - 1);
                child.measure(
                        MeasureSpec.makeMeasureSpec(Math.round(r[2] * w), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.round(r[3] * h), MeasureSpec.EXACTLY));
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (i == 0) {
                child.layout(0, 0, w, h);
            } else {
                float[] f = rects.get(i - 1);
                int x = Math.round(f[0] * w), y = Math.round(f[1] * h);
                child.layout(x, y, x + Math.round(f[2] * w), y + Math.round(f[3] * h));
            }
        }
    }
}
