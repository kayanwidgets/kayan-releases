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
    private final Paint glossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final android.graphics.Matrix beadMatrix = new android.graphics.Matrix();
    private android.graphics.RadialGradient sphere, sheen;
    private float builtFor = -1f;
    private Drawable tassel;
    private int done, total;
    private String label = "اضغط للعد";

    public BeadRing(Context c) {
        super(c);
        // the file's bead is a sphere: light lavender at 35%/40%, purple through the middle,
        // near-black at the rim, with a white gloss on top. Built per bead size in onDraw.
        empty.setColor(Ui.color(c, R.color.surface));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Ui.dp(c, 1.37f));
        rim.setColor(Ui.color(c, R.color.gold_soft));
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(Ui.dp(c, 1.37f));
        gold.setColor(Ui.color(c, R.color.gold));
        word.setColor(Ui.color(c, R.color.text_secondary));
        word.setTextAlign(Paint.Align.CENTER);
        word.setTextSize(Ui.dp(c, 10));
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
        float r = size * 0.297f;             // the circle the bead centres sit on (240px ring)
        float br = size * 0.075f;            // the file's 36px bead
        if (br != builtFor) {
            builtFor = br;
            sphere = new android.graphics.RadialGradient(0, 0, br * 1.05f,
                    new int[]{0xFFB98BF0, 0xFF6D28D9, 0xFF2E0F63},
                    new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP);
            bead.setShader(sphere);
            sheen = new android.graphics.RadialGradient(0, 0, br * 0.95f,
                    new int[]{0xB8FFFFFF, 0x00FFFFFF}, null,
                    android.graphics.Shader.TileMode.CLAMP);
            glossPaint.setShader(sheen);
        }
        float filled = total <= 0 ? 0 : Math.min(BEADS, BEADS * (done / (float) total));
        int whole = (int) Math.floor(filled);
        for (int i = 0; i < BEADS; i++) {
            double a = Math.toRadians(-90 + i * (360.0 / BEADS));
            float x = (float) (cx + r * Math.cos(a));
            float y = (float) (cy + r * Math.sin(a));
            boolean said = i < whole || (i == whole && filled - whole > 0.5f);
            beadMatrix.setTranslate(x, y);
            sphere.setLocalMatrix(beadMatrix);
            canvas.drawCircle(x, y, br, bead);
            canvas.drawCircle(x, y, br, said ? gold : rim);
            // the file's gloss sits at 32%/42% of the bead
            beadMatrix.setTranslate(x - br * 0.18f, y - br * 0.20f);
            sheen.setLocalMatrix(beadMatrix);
            canvas.drawCircle(x, y, br * 0.95f, glossPaint);
        }
        if (tassel != null) {
            int tw = (int) (size * 0.167f), th = (int) (size * 0.275f);
            int tx = (int) (cx - tw / 2f);
            int ty = (int) (cy + r + size * 0.065f);
            tassel.setBounds(tx, ty, tx + tw, ty + th);
            tassel.draw(canvas);
        }
        // the label must fit the space inside the beads: at a small ring or a bold face it used
        // to run past the view and look cut, so it is measured and shrunk to fit every draw
        float inner = 2f * (r - br) * 0.94f;
        float wanted = Ui.dp(getContext(), 10);
        word.setTextSize(wanted);
        float textW = word.measureText(label);
        if (textW > inner && textW > 0) {
            word.setTextSize(Math.max(Ui.dp(getContext(), 7), wanted * inner / textW));
        }
        android.graphics.Paint.FontMetrics fm = word.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, cx, baseline, word);
    }
}
