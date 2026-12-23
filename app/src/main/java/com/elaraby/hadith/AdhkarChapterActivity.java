package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.ui.Ui;

/**
 * One باب, one ذكر at a time: the cream gold-framed card with the text and its vocalisation,
 * the book's own count wording, the grading where the dataset has one, the reference under it,
 * the large counter, «تم التسبيح», and previous/next.
 */
public class AdhkarChapterActivity extends BaseActivity {

    public static final String EXTRA_CHAPTER = "adhkar_chapter";
    public static final String EXTRA_INDEX = "adhkar_index";

    private int chapterNum = 27;
    private int index = 0;
    private Adhkar.Chapter ch;
    private TextView counterNum;
    private TextView counterSub;
    private TextView donePill;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        chapterNum = getIntent().getIntExtra(EXTRA_CHAPTER, 27);
        index = getIntent().getIntExtra(EXTRA_INDEX, 0);
        ch = Adhkar.chapter(chapterNum);
        if (ch == null || ch.items.isEmpty()) {
            finish();
            return;
        }
        index = Math.max(0, Math.min(ch.items.size() - 1, index));
        setScreen(build(), false);
    }

    private Adhkar.Dhikr item() {
        return ch.items.get(index);
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, ch.title, true));

        LinearLayout pos = Ui.row(this);
        pos.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(pos, this, 16, 0, 16, 6);
        TextView at = Ui.text(this, Digits.ar(index + 1) + " من " + Digits.ar(ch.items.size()), 12,
                R.color.text_muted, false);
        pos.addView(at);
        View gap = new View(this);
        pos.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView done = Ui.text(this, "تمّ " + Digits.ar(Adhkar.Progress.doneIn(this, ch)) + " من "
                + Digits.ar(ch.dhikrCount()), 12, R.color.text_muted, false);
        pos.addView(done);
        page.addView(pos);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 12);

        final Adhkar.Dhikr d = item();
        body.addView(card(d));
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the counter and the two arrows stay put at the foot of the screen while the text scrolls
        LinearLayout footWrap = Ui.column(this);
        Ui.pad(footWrap, this, 16, 8, 16, 18);
        footWrap.addView(footer(d));
        page.addView(footWrap);
        return page;
    }

    private View card(Adhkar.Dhikr d) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(card, this, 18, 18, 18, 16);

        TextView text = Ui.text(this, d.text, 20 * ThemeManager.readingFactor(this),
                R.color.text_primary, false);
        text.setTypeface(Ui.naskh(this));
        text.setLineSpacing(Ui.dp(this, 9), 1f);
        card.addView(text);

        if (d.countText != null && !d.countText.trim().isEmpty()) {
            TextView c = Ui.text(this, "العدد: " + d.countText.trim(), 12.5f, R.color.text_muted, false);
            Ui.margin(c, this, 0, 12, 0, 0);
            card.addView(c);
        }

        if (d.grade != null) {
            LinearLayout line = Ui.row(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            Ui.margin(line, this, 0, 10, 0, 0);
            TextView g = Ui.text(this, d.grade, 11.5f, R.color.brand, true);
            g.setBackground(Ui.stroked(this, R.color.surface_alt, 12, R.color.gold_edge, 1));
            g.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
            line.addView(g);
            String basis = "albani_sahih_reference".equals(d.gradeBasis)
                    ? "الألباني — صحيح الكلم الطيب" : "الألباني — كما نقله المؤلف";
            TextView b = Ui.text(this, basis, 11, R.color.text_muted, false);
            Ui.margin(b, this, 8, 0, 0, 0);
            line.addView(b);
            card.addView(line);
        }

        if (d.note != null && !d.note.trim().isEmpty()) {
            TextView n = Ui.text(this, d.note.trim(), 11.5f, R.color.text_muted, false);
            Ui.margin(n, this, 0, 8, 0, 0);
            card.addView(n);
        }

        if (d.reference != null && !d.reference.trim().isEmpty()) {
            View line = Ui.divider(this);
            Ui.margin(line, this, 0, 14, 0, 10);
            card.addView(line);
            // the reference is a citation he may need to read: not a footnote size
            TextView r = Ui.text(this, d.reference.trim(), 13, R.color.text_primary, false);
            r.setAlpha(0.78f);
            r.setLineSpacing(Ui.dp(this, 6), 1f);
            card.addView(r);
        }
        return card;
    }

    /** the large counter, «تم التسبيح», and the two arrows */
    private View footer(final Adhkar.Dhikr d) {
        LinearLayout foot = Ui.row(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);

        foot.addView(arrow(false));
        View gapL = new View(this);
        foot.addView(gapL, new LinearLayout.LayoutParams(0, 1, 1f));

        LinearLayout mid = Ui.column(this);
        mid.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(Ui.round(this, R.color.brand, 999));
        LinearLayout inner = Ui.column(this);
        inner.setGravity(Gravity.CENTER);
        // one line, so the count reads as a count: a lone Arabic zero is a dot on its own
        counterNum = Ui.text(this, "", d.target > 0 ? 17 : 18, R.color.on_brand, true);
        counterNum.setGravity(Gravity.CENTER);
        counterSub = Ui.text(this, "", 10.5f, R.color.on_brand, false);
        counterSub.setGravity(Gravity.CENTER);
        inner.addView(counterNum);
        circle.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        circle.setOnClickListener(v -> tap(d));
        mid.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 104), Ui.dp(this, 104)));

        donePill = Ui.text(this, "تم التسبيح", 13, R.color.brand, true);
        donePill.setGravity(Gravity.CENTER);
        donePill.setBackground(Ui.goldFrame(this, R.color.surface, 18));
        donePill.setPadding(Ui.dp(this, 18), Ui.dp(this, 9), Ui.dp(this, 18), Ui.dp(this, 9));
        donePill.setOnClickListener(v -> tap(d));
        LinearLayout.LayoutParams dp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        dp.topMargin = Ui.dp(this, 10);
        mid.addView(donePill, dp);

        TextView share = Ui.text(this, "مشاركة", 12, R.color.text_muted, false);
        share.setGravity(Gravity.CENTER);
        share.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        share.setOnClickListener(v -> share(d));
        LinearLayout.LayoutParams shp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        shp.topMargin = Ui.dp(this, 4);
        mid.addView(share, shp);

        foot.addView(mid);
        View gapR = new View(this);
        foot.addView(gapR, new LinearLayout.LayoutParams(0, 1, 1f));
        foot.addView(arrow(true));

        refresh(d);
        return foot;
    }

    private View arrow(boolean next) {
        int target = next ? index + 1 : index - 1;
        boolean live = target >= 0 && target < ch.items.size();
        android.widget.ImageView iv = Ui.icon(this, R.drawable.ic_back, 26);
        iv.setRotation(next ? 0f : 180f);   // RTL: the next page is the one on the left
        iv.setColorFilter(Ui.color(this, live ? R.color.text_primary : R.color.divider),
                PorterDuff.Mode.SRC_IN);
        iv.setAlpha(live ? 1f : 0.5f);
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER);
        box.addView(iv);
        box.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        if (live) {
            box.setOnClickListener(v -> {
                Intent i = new Intent(this, AdhkarChapterActivity.class);
                i.putExtra(EXTRA_CHAPTER, chapterNum);
                i.putExtra(EXTRA_INDEX, next ? index + 1 : index - 1);
                startActivity(i);
                finish();
            });
        }
        return box;
    }

    private void tap(Adhkar.Dhikr d) {
        if (d.isInstruction()) return;
        Adhkar.Progress.tap(this, d);
        refresh(d);
    }

    private void refresh(Adhkar.Dhikr d) {
        if (counterNum == null || counterSub == null || donePill == null) return;
        if (d.target > 0) {
            int n = Adhkar.Progress.taps(this, d.id);
            boolean done = n >= d.target;
            counterNum.setText(done ? "✓" : Digits.ar(n) + " من " + Digits.ar(d.target));
            counterSub.setText(done ? "" : "مرة");
            donePill.setText(done ? "تمّ ✓" : "تم التسبيح");
        } else {
            boolean done = Adhkar.Progress.done(this, d);
            counterNum.setText(done ? "✓" : "تم");
            counterSub.setText(done ? "تمّ" : "");
            donePill.setText(done ? "تمّ ✓" : "تم التسبيح");
        }
    }

    /** the text, its reference, and where it comes from: nothing added, nothing trimmed */
    private void share(Adhkar.Dhikr d) {
        StringBuilder b = new StringBuilder(d.text.trim());
        if (d.grade != null) b.append("\n\n").append(d.grade);
        if (d.reference != null && !d.reference.trim().isEmpty()) {
            b.append("\n").append(d.reference.trim());
        }
        b.append("\n\n— أذكار من حصن المسلم · هدي النبي ﷺ");
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, b.toString());
        startActivity(Intent.createChooser(i, "مشاركة الذكر"));
    }
}
