package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ornaments;
import com.elaraby.hadith.ui.RingView;
import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.ui.Ui;

/**
 * The dhikr screen, to the owner's mockup: the photo behind a gold arch holding the dhikr in
 * dark purple, the reference in parentheses under it, the ring counter with «من ٣٣» inside,
 * استماع and مشاركة either side, «تم التسبيح», and السابق / التالي at the foot.
 */
public class AdhkarChapterActivity extends BaseActivity {

    public static final String EXTRA_CHAPTER = "adhkar_chapter";
    public static final String EXTRA_INDEX = "adhkar_index";
    public static final String EXTRA_TITLE = "adhkar_title";

    private int chapterNum = 27;
    private int index = 0;
    private Adhkar.Chapter ch;
    private String titleOverride;
    private RingView ring;
    private TextView donePill;
    private ImageView checkIcon;
    /** The done beat before the screen moves on by itself, and its one-shot guard. */
    private final Handler beat = new Handler(Looper.getMainLooper());
    private boolean advancing;
    private static final long BEAT_MS = 1100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        chapterNum = getIntent().getIntExtra(EXTRA_CHAPTER, 27);
        index = getIntent().getIntExtra(EXTRA_INDEX, 0);
        titleOverride = getIntent().getStringExtra(EXTRA_TITLE);
        ch = Adhkar.chapter(chapterNum);
        if (ch == null || ch.items.isEmpty()) {
            finish();
            return;
        }
        index = Math.max(0, Math.min(ch.items.size() - 1, index));
        setScreen(build(), false);
    }

    @Override
    protected boolean wantsDomeBand() { return true; }

    private Adhkar.Dhikr item() {
        return ch.items.get(index);
    }

    private String screenTitle() {
        return titleOverride != null ? titleOverride : ch.title;
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Ui.color(this, R.color.bg));
        page.addView(topBar());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 0, 0, 0, 12);

        final Adhkar.Dhikr d = item();
        body.addView(hero(d));
        body.addView(referenceLine(d));

        LinearLayout counter = Ui.row(this);
        counter.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(counter, this, 10, 10, 10, 6);
        counter.addView(roundAction(R.drawable.i3_play, "استماع", null));
        View gapL = new View(this);
        counter.addView(gapL, new LinearLayout.LayoutParams(0, 1, 1f));

        ring = new RingView(this);
        FrameLayout ringBox = new FrameLayout(this);
        ringBox.addView(ring, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView label = Ui.text(this, "", 10.5f, R.color.text_muted, false);
        label.setGravity(Gravity.CENTER);
        counter.addView(ringBox, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 150)));

        View gapR = new View(this);
        counter.addView(gapR, new LinearLayout.LayoutParams(0, 1, 1f));
        counter.addView(roundAction(R.drawable.i3_scroll, "مشاركة", v -> share(d)));
        body.addView(counter);

        // the mockup's pill: a gold check beside the words, inside a cream pill
        LinearLayout pill = Ui.row(this);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(Ui.stroked(this, R.color.surface, 26, R.color.gold_edge, 1));
        donePill = Ui.text(this, "تم التسبيح", 15, R.color.text_primary, true);
        donePill.setGravity(Gravity.CENTER);
        pill.addView(donePill);
        checkIcon = Ui.icon(this, R.drawable.i3_check, 22);
        Ui.margin(checkIcon, this, 8, 0, 0, 0);
        pill.addView(checkIcon);
        pill.setOnClickListener(v -> tap(d));
        Ui.pad(pill, this, 18, 12, 18, 12);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dp.leftMargin = Ui.dp(this, 40);
        dp.rightMargin = Ui.dp(this, 40);
        dp.topMargin = Ui.dp(this, 6);
        body.addView(pill, dp);

        body.addView(pager());
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        refresh(d);
        return page;
    }

    private View topBar() {
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(bar, this, 12, 10, 12, 6);
        bar.setBackgroundColor(Ui.color(this, R.color.bg));
        bar.addView(Ui.icon(this, R.drawable.i3_star, 22));
        TextView t = Ui.text(this, screenTitle(), 19, R.color.text_primary, true);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Ui.naskh(this));
        bar.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView back = Ui.icon(this, R.drawable.ic_back, 22);
        back.setRotation(180f);
        back.setColorFilter(Ui.color(this, R.color.text_primary), PorterDuff.Mode.SRC_IN);
        back.setOnClickListener(v -> finish());
        bar.addView(back);
        return bar;
    }

    /**
     * His gold arch holding the dhikr itself, on the page, with no stock photograph behind it:
     * the mockup's dhikr screen is the cream page and the arch, nothing else.
     */
    private View hero(Adhkar.Dhikr d) {
        FrameLayout frame = new FrameLayout(this);
        int w = getResources().getDisplayMetrics().widthPixels;
        // His night scene from the cover he sent, cropped above the title plate: the arch sits on it.
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.adhkar_night);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        frame.addView(art, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(w * 635f / 1024f)));

        LinearLayout arch = Ui.column(this);
        arch.setGravity(Gravity.CENTER);
        arch.setBackground(new Ornaments.Arch(Ui.color(this, R.color.surface),
                Ui.color(this, R.color.gold)));
        Ui.pad(arch, this, 24, 54, 24, 30);

        TextView text = Ui.text(this, d.text.trim(), 20 * ThemeManager.readingFactor(this),
                R.color.text_primary, false);
        text.setTypeface(Ui.naskh(this));
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(Ui.dp(this, 10), 1f);
        arch.addView(text);

        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(
                Math.round(w * 0.86f), ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        ap.bottomMargin = Math.round(w * 0.03f);
        ap.topMargin = Math.round(w * 0.03f);
        frame.addView(arch, ap);
        return frame;
    }

    /** the reference in the mockup's parenthetical form, with a flourish either side */
    private View referenceLine(Adhkar.Dhikr d) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER);
        Ui.pad(row, this, 18, 10, 18, 2);
        // the dataset's own wording, unrepaired; the only decision here is where the line stops
        String ref = com.elaraby.hadith.data.ReferenceText.display(d);
        if (d.grade != null) ref = ref.isEmpty() ? d.grade : d.grade + " — " + ref;
        TextView t = Ui.text(this, ref.isEmpty() ? "" : "( " + ref + " )", 13, R.color.gold, false);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(Ui.dp(this, 4), 1f);
        t.setMaxLines(4);
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /** a round cream button with a 3D icon and its label, as the mockup has either side */
    private View roundAction(int icon, String label, View.OnClickListener click) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(Ui.stroked(this, R.color.surface, 999, R.color.gold_edge, 1));
        ImageView iv = Ui.icon(this, icon, 22);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        col.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
        TextView t = Ui.text(this, label, 11.5f, R.color.text_muted, false);
        Ui.margin(t, this, 0, 5, 0, 0);
        col.addView(t);
        if (click != null) {
            circle.setOnClickListener(click);
            t.setOnClickListener(click);
        }
        return col;
    }

    private View pager() {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(row, this, 14, 12, 14, 6);
        boolean hasPrev = index > 0;
        boolean hasNext = index + 1 < ch.items.size();

        TextView prev = pagerButton("السابق", false, hasPrev);
        prev.setOnClickListener(v -> go(-1));
        row.addView(prev, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(Ui.dp(this, 10), 1));

        TextView next = pagerButton("التالي", true, hasNext);
        next.setOnClickListener(v -> go(1));
        row.addView(next, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private TextView pagerButton(String label, boolean next, boolean live) {
        TextView t = Ui.text(this, label, 14, next ? R.color.on_brand : R.color.text_primary, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(next ? Ui.stroked(this, R.color.brand, 22, R.color.gold, 1)
                : Ui.stroked(this, R.color.surface, 22, R.color.divider, 1));
        t.setAlpha(live ? 1f : 0.45f);
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        t.setEnabled(live);
        return t;
    }

    private void go(int step) {
        int target = index + step;
        if (target < 0 || target >= ch.items.size()) return;
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        i.putExtra(EXTRA_CHAPTER, chapterNum);
        i.putExtra(EXTRA_INDEX, target);
        if (titleOverride != null) i.putExtra(EXTRA_TITLE, titleOverride);
        startActivity(i);
        finish();
    }

    /**
     * One tap counts. When that tap completes the record, the done state stays on screen for a beat
     * so the check is seen, then the screen moves to the next dhikr by itself. The guard stops a
     * fast second tap from starting a second advance, so nothing is skipped.
     */
    private void tap(Adhkar.Dhikr d) {
        if (d.isInstruction()) return;
        boolean wasDone = Adhkar.Progress.done(this, d);
        Adhkar.Progress.tap(this, d);
        refresh(d);
        if (!wasDone && Adhkar.Progress.done(this, d) && !advancing) {
            advancing = true;
            beat.postDelayed(() -> {
                advancing = false;
                int next = nextDhikr();
                if (next >= 0) goTo(next);
            }, BEAT_MS);
        }
    }

    /** The next record a reader would say; -1 at the end of the chapter, where nothing wraps. */
    private int nextDhikr() {
        for (int i = index + 1; i < ch.items.size(); i++) {
            if (!ch.items.get(i).isInstruction()) return i;
        }
        return -1;
    }

    private void goTo(int target) {
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        i.putExtra(EXTRA_CHAPTER, chapterNum);
        i.putExtra(EXTRA_INDEX, target);
        if (titleOverride != null) i.putExtra(EXTRA_TITLE, titleOverride);
        startActivity(i);
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        beat.removeCallbacksAndMessages(null);
        advancing = false;
    }

    private void refresh(Adhkar.Dhikr d) {
        if (ring == null || donePill == null) return;
        if (d.target > 0) {
            int n = Adhkar.Progress.taps(this, d.id);
            boolean done = n >= d.target;
            ring.set(n, d.target);
            donePill.setText(done ? "تمّ" : "تم التسبيح");
            if (checkIcon != null) checkIcon.setVisibility(done ? View.VISIBLE : View.GONE);
        } else {
            boolean done = Adhkar.Progress.done(this, d);
            ring.setCustom(done ? "\u2713" : "تم", "");
            donePill.setText(done ? "تمّ" : "تم التسبيح");
            if (checkIcon != null) checkIcon.setVisibility(done ? View.VISIBLE : View.GONE);
        }
    }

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
