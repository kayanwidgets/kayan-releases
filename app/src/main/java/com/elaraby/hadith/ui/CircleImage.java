package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

/** A photo drawn as a circle, filled edge to edge, the way the mockup's thumbnails are. */
public class CircleImage extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private BitmapShader shader;
    private Bitmap bitmap;
    private float radius;

    public CircleImage(Context c, int drawableRes) {
        super(c);
        bitmap = BitmapFactory.decodeResource(getResources(), drawableRes);
        if (bitmap != null) {
            shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        }
        paint.setShader(shader);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        radius = Math.min(w, h) / 2f;
        if (shader != null) {
            Matrix m = new Matrix();
            float scale = Math.max(radius * 2f / bitmap.getWidth(),
                    radius * 2f / bitmap.getHeight());
            m.setScale(scale, scale);
            m.postTranslate((radius * 2f - bitmap.getWidth() * scale) / 2f,
                    (radius * 2f - bitmap.getHeight() * scale) / 2f);
            shader.setLocalMatrix(m);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, paint);
    }
}
