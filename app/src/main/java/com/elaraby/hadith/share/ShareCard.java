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
        List<Bitmap> pages = buildPages(c, h);
        return pages.isEmpty() ? Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888) : pages.get(0);
    }

    /**
     * The card, split across as many pages as the matn needs. A very long hadith used to be
     * drawn on one tall picture, which Facebook and WhatsApp shrink until it cannot be read;
     * pages of a normal shape keep the type at a readable size when it is sent as a photo.
     * Nothing is ever cut: every line of the matn is on exactly one page.
     */
    public static List<Bitmap> buildPages(Context c, Hadith h) {
        Typeface naskh = Ui.naskh(c);
        String body = h.text == null ? "" : h.text.trim();
        Paint measure = new Paint(Paint.ANTI_ALIAS_FLAG);
        measure.setTypeface(naskh);
        measure.setTextAlign(Paint.Align.CENTER);
        float maxW = (W - 64 - 64) - 140;
        float maxH = 950f;

        // Line width comes from the type size, not from font metrics: Naskh advances about
        // 0.45 em per character, and 0.5 keeps every line inside the frame. This also means the
        // wrap is the same everywhere, whatever font the device happens to load.
        float size = 52;
        List<String> lines = wrapOrEstimate(measure, body, maxW, size);
        if (lines.size() * size * 1.42f > maxH) {
            size = 44;                       // still comfortable in a photo, and more per page
            lines = wrapOrEstimate(measure, body, maxW, size);
        }
        float lh = size * 1.42f;
        int perPage = Math.max(1, (int) (maxH / lh));

        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < lines.size(); i += perPage) {
            chunks.add(new ArrayList<>(lines.subList(i, Math.min(lines.size(), i + perPage))));
        }
        if (chunks.isEmpty()) chunks.add(new ArrayList<>());

        List<Bitmap> out = new ArrayList<>();
        for (int p = 0; p < chunks.size(); p++) {
            out.add(drawPage(c, h, chunks.get(p), size, lh, p + 1, chunks.size()));
        }
        return out;
    }

    private static Bitmap drawPage(Context c, Hadith h, List<String> lines, float size, float lh,
                                   int page, int pages) {
        Typeface naskh = Ui.naskh(c);
        Typeface cairo = Ui.cairo(c);
        int gold = Color.parseColor("#E3C069");
        int goldDim = Color.parseColor("#B9924A");
        int cream = Color.parseColor("#FBF8F3");
        int muted = Color.parseColor("#C9BCE4");

        float l = 64, t = 220, r = W - 64;
        float b = t + Math.max(1, lines.size()) * lh + 170;   // a little air under the last line
        int hh = Math.max(H, Math.round(b + 330));

        Bitmap bmp = Bitmap.createBitmap(W, hh, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, 0, hh,
                Color.parseColor("#3A2160"), Color.parseColor("#1B0F2E"), Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, W, hh, bg);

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

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(naskh);
        text.setTextSize(size);
        text.setColor(cream);
        text.setTextAlign(Paint.Align.CENTER);
        float y = (t + b) / 2f - (lines.size() * lh) / 2f + size;
        for (String line : lines) {
            cv.drawText(line, W / 2f, y, text);
            y += lh;
        }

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
                W / 2f, hh - 60, foot);

        if (pages > 1) {
            Paint pg = new Paint(Paint.ANTI_ALIAS_FLAG);
            pg.setTypeface(cairo);
            pg.setTextSize(26);
            pg.setColor(goldDim);
            pg.setTextAlign(Paint.Align.CENTER);
            cv.drawText(ar(String.valueOf(page)) + " / " + ar(String.valueOf(pages)),
                    W / 2f, hh - 104, pg);
        }
        return bmp;
    }

    /** wrap by an estimated advance per character, so the same text lays out the same way */
    private static List<String> wrapOrEstimate(Paint p, String text, float maxW, float size) {
        int perLine = Math.max(8, (int) (maxW / (size * 0.50f)));
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n")) {
            String[] words = para.trim().split("\\s+");
            StringBuilder cur = new StringBuilder();
            for (String w : words) {
                if (w.isEmpty()) continue;
                if (cur.length() + w.length() + 1 > perLine && cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                if (cur.length() > 0) cur.append(' ');
                cur.append(w);
            }
            if (cur.length() > 0) out.add(cur.toString());
        }
        return out;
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
