package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.elaraby.hadith.R;

/**
 * The tasbih counter as the mockup draws it: a circle of twelve beads with a tassel at the foot.
 * The beads fill in proportion to how much of the count is done, so a count of three fills the
 * first bead at the first tap and the ring closes when the count is finished.
 */
public class BeadRing extends View {

    private static final int BEADS = 12;

    private final Paint bead = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint empty = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint word = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private Drawable tassel;
    private int done, total;
    private String label = "اضغط للعد";

    public BeadRing(Context c) {
        super(c);
        // the file's beads are little spheres: a purple gradient with a light rim and a gap between
        bead.setShader(new android.graphics.LinearGradient(0, 0, 0, Ui.dp(c, 40),
                Ui.color(c, R.color.brand_light), Ui.color(c, R.color.brand),
                android.graphics.Shader.TileMode.CLAMP));
        empty.setColor(Ui.color(c, R.color.surface));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1.5f, Ui.dp(c, 1.5f)));
        rim.setColor(Ui.color(c, R.color.gold_soft));
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(Math.max(2f, Ui.dp(c, 2)));
        gold.setColor(Ui.color(c, R.color.gold));
        word.setColor(Ui.color(c, R.color.text_muted));
        word.setTextAlign(Paint.Align.CENTER);
        word.setTextSize(Ui.dp(c, 11));
        tassel = c.getDrawable(R.drawable.art_tassel);
    }

    public void set(int done, int total, String label) {
        this.done = Math.max(0, done);
        this.total = Math.max(0, total);
        if (label != null) this.label = label;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float size = Math.min(w, h);
        float r = size * 0.34f;              // the circle the bead centres sit on
        float br = size * 0.068f;            // bead radius, with a real gap to its neighbours
        float filled = total <= 0 ? 0 : Math.min(BEADS, BEADS * (done / (float) total));
        int whole = (int) Math.floor(filled);
        for (int i = 0; i < BEADS; i++) {
            double a = Math.toRadians(-90 + i * (360.0 / BEADS));
            float x = (float) (cx + r * Math.cos(a));
            float y = (float) (cy + r * Math.sin(a));
            boolean said = i < whole || (i == whole && filled - whole > 0.5f);
            canvas.drawCircle(x, y, br, bead);
            canvas.drawCircle(x, y, br, said ? gold : rim);
        }
        if (tassel != null) {
            int tw = (int) (size * 0.15f), th = (int) (size * 0.27f);
            int tx = (int) (cx - tw / 2f);
            int ty = (int) (cy + r + br * 0.6f);
            tassel.setBounds(tx, ty, tx + tw, ty + th);
            tassel.draw(canvas);
        }
        canvas.drawText(label, cx, cy + word.getTextSize() * 0.35f, word);
    }
}
