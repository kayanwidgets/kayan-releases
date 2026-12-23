package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.Color;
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
import android.widget.Toast;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.RingView;
import com.elaraby.hadith.ui.Ui;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.ThemeManager;


/**
 * The dhikr screen, as his second drawing has it: the purple title bar, the cream page inside the
 * gold frame, the dhikr in large naskh, the ornament, the counter with a button either side, the
 * listen pill and the progress row.
 *
 * «فضل الذكر» is deliberately absent: the dataset carries no virtue text for any record, and a
 * virtue we composed ourselves is the last thing this app should contain.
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
    private TextView progressWords;
    private View progressBar;
    private ImageView checkIcon;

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

    private Adhkar.Dhikr item() {
        return ch.items.get(index);
    }

    private String screenTitle() {
        return titleOverride != null ? titleOverride : ch.title;
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Color.TRANSPARENT);
        page.addView(titleBar());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 14, 10, 14, 0);

        final Adhkar.Dhikr d = item();
        body.addView(dhikrCard(d));
        Ui.spacer(this, 12);
        body.addView(counterRow(d));
        Ui.spacer(this, 12);
        body.addView(listenPill());
        Ui.spacer(this, 14);
        body.addView(progressRow(d));

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(Ui.domeBand(this, R.drawable.adhkar_band_new, 92));
        refresh(d);
        return page;
    }

    /** his purple bar: the star on the right, the title in the middle, the chevron on the left */
    private View titleBar() {
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.color(this, R.color.brand));
        Ui.pad(bar, this, 14, 12, 14, 12);

        ImageView star = new ImageView(this);
        star.setImageResource(R.drawable.adhkar_ic_star);
        star.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        star.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bar.addView(star);

        TextView t = Ui.text(this, screenTitle(), 18, R.color.on_brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        bar.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        back.setScaleType(ImageView.ScaleType.FIT_CENTER);
        back.setOnClickListener(v -> finish());
        bar.addView(back);
        return bar;
    }

    /** the cream page inside his gold frame: the dhikr, then the ornament */
    private View dhikrCard(Adhkar.Dhikr d) {
        LinearLayout card = Ui.column(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 22));
        Ui.pad(card, this, 18, 26, 18, 18);

        TextView text = Ui.text(this, d.text.trim(),
                21 * ThemeManager.readingFactor(this), R.color.header_title, true);
        text.setTypeface(Ui.naskh(this));
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(Ui.dp(this, 12), 1f);
        card.addView(text);

        ImageView divider = new ImageView(this);
        divider.setImageResource(R.drawable.adhkar_divider);
        divider.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Ui.margin(divider, this, 0, 14, 0, 0);
        card.addView(divider, new LinearLayout.LayoutParams(
                Ui.dp(this, 210), Ui.dp(this, 20)));

        // the reference in the dataset's own words, kept under the ornament, never rewritten
        String ref = com.elaraby.hadith.data.ReferenceText.display(d);
        if (d.grade != null) ref = ref.isEmpty() ? d.grade : d.grade + " — " + ref;
        if (!ref.isEmpty()) {
            TextView r = Ui.text(this, "( " + ref + " )", 12, R.color.gold, false);
            r.setTypeface(Ui.naskh(this));
            r.setGravity(Gravity.CENTER);
            r.setMaxLines(3);
            Ui.margin(r, this, 0, 8, 0, 0);
            card.addView(r);
        }
        return card;
    }

    /** the counter: his gold ring, the number inside, a purple button either side */
    private View counterRow(final Adhkar.Dhikr d) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(row, this, 6, 0, 6, 0);

        boolean hasNext = nextDhikr() >= 0;
        ImageView next = roundButton(R.drawable.ic_back, hasNext);
        next.setOnClickListener(v -> {
            int t = nextDhikr();
            if (t >= 0) goTo(t);
        });
        row.addView(next);

        ring = new RingView(this);
        ring.setPalette(R.color.gold_soft, R.color.brand);
        FrameLayout ringBox = new FrameLayout(this);
        ringBox.addView(ring, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ringBox.setOnClickListener(v -> tap(d));
        row.addView(ringBox, new LinearLayout.LayoutParams(
                Ui.dp(this, 150), Ui.dp(this, 150)));

        ImageView prev = roundButton(R.drawable.ic_back, index > 0);
        prev.setRotation(180f);
        prev.setOnClickListener(v -> go(-1));
        row.addView(prev);
        return row;
    }

    private ImageView roundButton(int icon, boolean live) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        iv.setBackground(Ui.stroked(this, R.color.brand, 999, R.color.gold, 1.5f));
        iv.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        iv.setAlpha(live ? 1f : 0.4f);
        iv.setEnabled(live);
        return iv;
    }

    /** his wide purple pill. No recording is bundled for the records yet, and it says so. */
    private View listenPill() {
        LinearLayout pill = Ui.row(this);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(Ui.stroked(this, R.color.brand, 999, R.color.gold, 1.5f));
        Ui.pad(pill, this, 18, 13, 18, 13);

        ImageView speaker = new ImageView(this);
        speaker.setImageResource(R.drawable.i3_play);
        speaker.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        speaker.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
        pill.addView(speaker);

        TextView t = Ui.text(this, "استمع للذكر", 15, R.color.on_brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        Ui.margin(t, this, 8, 0, 8, 0);
        pill.addView(t);

        pill.setOnClickListener(v -> Toast.makeText(this,
                "لا يوجد تسجيل صوتي لهذا الذكر بعد", Toast.LENGTH_SHORT).show());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, 26), 0, Ui.dp(this, 26), 0);
        pill.setLayoutParams(lp);
        return pill;
    }

    /** his progress row: the green check, the words, and the thin bar under them */
    private View progressRow(final Adhkar.Dhikr d) {
        LinearLayout col = Ui.column(this);
        Ui.pad(col, this, 8, 0, 8, 8);

        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.i3_check);
        checkIcon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        checkIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(checkIcon);

        progressWords = Ui.text(this, "", 12.5f, R.color.text_secondary, false);
        progressWords.setGravity(Gravity.CENTER);
        row.addView(progressWords, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(row);

        FrameLayout track = new FrameLayout(this);
        track.setBackground(Ui.round(this, R.color.divider, 999));
        progressBar = new View(this);
        progressBar.setBackground(Ui.round(this, R.color.brand, 999));
        track.addView(progressBar, new FrameLayout.LayoutParams(0, Ui.dp(this, 6)));
        Ui.margin(track, this, 4, 8, 4, 0);
        col.addView(track, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 6)));
        track.setOnClickListener(v -> tap(d));
        return col;
    }

    private void go(int step) {
        int target = index + step;
        if (target < 0 || target >= ch.items.size()) return;
        goTo(target);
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
        if (ring == null || progressWords == null) return;
        int done = Adhkar.Progress.taps(this, d.id);
        boolean finished = Adhkar.Progress.done(this, d);
        if (d.target > 0) {
            ring.set(done, d.target);
            progressWords.setText("تم التسبيح " + Digits.ar(done) + " مرة من "
                    + Digits.ar(d.target));
            float share = Math.min(1f, done / (float) d.target);
            setBar(share);
        } else {
            ring.setCustom(finished ? "\u2713" : "تم", "");
            progressWords.setText(finished ? "تمّ" : "اضغط لتُتمّ الذكر");
            setBar(finished ? 1f : 0f);
        }
        if (checkIcon != null) checkIcon.setAlpha(finished ? 1f : 0.25f);
    }

    /** the thin bar under the words, filled to the share of the count that is done */
    private void setBar(float share) {
        if (progressBar == null || !(progressBar.getParent() instanceof View)) return;
        View parent = (View) progressBar.getParent();
        int full = parent.getWidth();
        if (full <= 0) {
            parent.post(() -> setBar(share));
            return;
        }
        ViewGroup.LayoutParams lp = progressBar.getLayoutParams();
        lp.width = Math.round(full * Math.max(0f, Math.min(1f, share)));
        progressBar.setLayoutParams(lp);
    }
}
