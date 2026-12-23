package com.elaraby.hadith.share;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.elaraby.hadith.R;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws one hadith as a shareable picture in the app's own identity: the night
 * purple, a gold frame, the matn exactly as the source holds it, and the source
 * and number underneath. Nothing is added to the text.
 */
public final class ShareCard {

    private static final int W = 1080;
    private static final int H = 1500;

    private static final String AR = "٠١٢٣٤٥٦٧٨٩";

    private ShareCard() {}

    private static String ar(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c >= '0' && c <= '9' ? AR.charAt(c - '0') : c);
        }
        return sb.toString();
    }

    public static Bitmap build(Context c, Hadith h) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, H,
                Color.parseColor("#3A2160"), Color.parseColor("#1B0F2E"), Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, H, bg);

        Typeface naskh = Ui.naskh(c);
        Typeface cairo = Ui.cairo(c);
        int gold = Color.parseColor("#E3C069");
        int goldDim = Color.parseColor("#B9924A");
        int cream = Color.parseColor("#FBF8F3");
        int muted = Color.parseColor("#C9BCE4");

        // app name plate
        Paint name = new Paint(Paint.ANTI_ALIAS_FLAG);
        name.setTypeface(Typeface.create(naskh, Typeface.BOLD));
        name.setTextSize(52);
        name.setColor(gold);
        name.setTextAlign(Paint.Align.CENTER);
        cv.drawText(c.getString(R.string.app_name), W / 2f, 130, name);

        Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        rule.setColor(goldDim);
        rule.setStrokeWidth(2);
        cv.drawLine(W / 2f - 90, 168, W / 2f + 90, 168, rule);

        // the frame
        float l = 64, t = 220, r = W - 64, b = 1170;
        Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(4);
        frame.setColor(gold);
        cv.drawRoundRect(new RectF(l, t, r, b), 34, 34, frame);
        Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);
        hair.setStyle(Paint.Style.STROKE);
        hair.setStrokeWidth(1.5f);
        hair.setColor(goldDim);
        cv.drawRoundRect(new RectF(l + 14, t + 14, r - 14, b - 14), 26, 26, hair);

        // the matn, exactly as the source holds it, shrinking to fit the frame
        String body = h.text == null ? "" : h.text.trim();
        float maxW = (r - l) - 140;
        float maxH = (b - t) - 140;
        float size = 56;
        List<String> lines = new ArrayList<>();
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(naskh);
        text.setColor(cream);
        text.setTextAlign(Paint.Align.CENTER);
        while (size >= 22) {
            text.setTextSize(size);
            lines = wrap(text, body, maxW);
            if (lines.size() * size * 1.42f <= maxH) break;
            size -= 2;
        }
        float lh = size * 1.42f;
        // A long hadith can still overflow at the smallest size: cut at the frame and
        // say so with an ellipsis, rather than drawing words over the source line.
        int fit = Math.max(1, (int) (maxH / lh));
        if (lines.size() > fit) {
            lines = new ArrayList<>(lines.subList(0, fit));
            String last = lines.get(lines.size() - 1);
            lines.set(lines.size() - 1, last + "…");
        }
        float y = (t + b) / 2f - (lines.size() * lh) / 2f + size;
        for (String line : lines) {
            cv.drawText(line, W / 2f, y, text);
            y += lh;
        }

        // source and number, from the record itself
        Paint src = new Paint(Paint.ANTI_ALIAS_FLAG);
        src.setTypeface(Typeface.create(cairo, Typeface.BOLD));
        src.setTextSize(40);
        src.setColor(gold);
        src.setTextAlign(Paint.Align.CENTER);
        String cite = Cards.sourceName(c, h.coll);
        if (!h.citation().isEmpty()) {
            cite = cite + "   ·   " + c.getString(R.string.number) + "  " + ar(h.citation());
        }
        cv.drawText(cite, W / 2f, b + 96, src);

        if (!h.companion().isEmpty()) {
            Paint comp = new Paint(Paint.ANTI_ALIAS_FLAG);
            comp.setTypeface(cairo);
            comp.setTextSize(28);
            comp.setColor(muted);
            comp.setTextAlign(Paint.Align.CENTER);
            cv.drawText(c.getString(R.string.narrator) + ": " + h.companion(), W / 2f, b + 150, comp);
        }

        Paint foot = new Paint(Paint.ANTI_ALIAS_FLAG);
        foot.setTypeface(cairo);
        foot.setTextSize(26);
        foot.setColor(muted);
        foot.setTextAlign(Paint.Align.CENTER);
        cv.drawText(c.getString(R.string.app_name) + " · " + c.getString(R.string.share_footer),
                W / 2f, H - 60, foot);

        return bmp;
    }

    private static List<String> wrap(Paint p, String s, float maxW) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n")) {
            String[] words = para.trim().split("\\s+");
            StringBuilder cur = new StringBuilder();
            for (String w : words) {
                if (w.isEmpty()) continue;
                String cand = cur.length() == 0 ? w : cur + " " + w;
                if (p.measureText(cand) <= maxW || cur.length() == 0) {
                    cur.setLength(0);
                    cur.append(cand);
                } else {
                    out.add(cur.toString());
                    cur.setLength(0);
                    cur.append(w);
                }
            }
            if (cur.length() > 0) out.add(cur.toString());
        }
        return out;
    }
}
