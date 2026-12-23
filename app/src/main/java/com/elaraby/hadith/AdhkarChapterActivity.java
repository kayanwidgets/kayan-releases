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
import com.elaraby.hadith.ui.Frac;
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

    // ---- boxes measured from his new 672x1456 template, as fractions of the screen ----
    private static final float[] B_TITLE = {0.215f, 0.028f, 0.570f, 0.050f};
    private static final float[] B_ARCH = {0.095f, 0.312f, 0.810f, 0.155f};
    private static final float[] B_RING = {0.3215f, 0.5345f, 0.357f, 0.165f};
    private static final float[] B_LISTEN = {0.090f, 0.575f, 0.130f, 0.060f};
    private static final float[] B_SHARE = {0.780f, 0.575f, 0.130f, 0.060f};
    private static final float[] B_PILL = {0.085f, 0.735f, 0.820f, 0.060f};
    private static final float[] B_PREV = {0.045f, 0.918f, 0.155f, 0.067f};
    private static final float[] B_CTA = {0.260f, 0.915f, 0.475f, 0.070f};
    private static final float[] B_NEXT = {0.755f, 0.918f, 0.190f, 0.067f};

    /** his whole dhikr screen is one picture; this class only writes into the boxes he left empty */
    private View build() {
        Frac frame = new Frac(this);
        frame.setBackgroundColor(Ui.color(this, R.color.bg));

        ImageView ground = new ImageView(this);
        ground.setImageResource(R.drawable.adhkar_dhikr_ground);
        ground.setScaleType(ImageView.ScaleType.FIT_XY);
        frame.addFull(ground);

        final Adhkar.Dhikr d = item();

        TextView title = Ui.text(this, screenTitle(), 17, R.color.on_brand, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        title.setAutoSizeTextTypeUniformWithConfiguration(11, 17, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        frame.add(title, B_TITLE);

        frame.add(archText(d), B_ARCH);

        ring = new RingView(this);
        ring.setPalette(R.color.gold_soft, R.color.brand);
        ring.setOnClickListener(v -> tap(d));
        frame.add(ring, B_RING);

        frame.add(roundButton(R.drawable.i3_play, true, "استمع للذكر", v -> Toast.makeText(this,
                "لا يوجد تسجيل صوتي لهذا الذكر بعد", Toast.LENGTH_SHORT).show()), B_LISTEN);

        frame.add(roundButton(R.drawable.i3_share, true, "مشاركة الذكر", v -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, d.text.trim());
            startActivity(Intent.createChooser(send, "مشاركة الذكر"));
        }), B_SHARE);

        frame.add(progressPill(d), B_PILL);

        boolean hasNext = nextDhikr() >= 0;
        // paging runs the way Arabic reads: the left chevron goes on to the next dhikr
        frame.add(pageButton(R.drawable.ic_back, hasNext, "الذكر التالي", v -> {
            int t2 = nextDhikr();
            if (t2 >= 0) goTo(t2);
        }), B_PREV);
        ImageView back = pageButton(R.drawable.ic_back, index > 0, "الذكر السابق", v -> go(-1));
        back.setRotation(180f);
        frame.add(back, B_NEXT);

        frame.add(nextButton(hasNext), B_CTA);

        refresh(d);
        return frame;
    }

    /** the dhikr inside his cream arch, sized so the longest record in the book still fits */
    private View archText(final Adhkar.Dhikr d) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        Ui.pad(col, this, 10, 6, 10, 4);

        TextView text = Ui.text(this, d.text.trim(),
                19 * ThemeManager.readingFactor(this), R.color.header_title, true);
        text.setTypeface(Ui.naskh(this));
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(Ui.dp(this, 6), 1f);
        text.setAutoSizeTextTypeUniformWithConfiguration(9, 21, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        col.addView(text, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        String ref = com.elaraby.hadith.data.ReferenceText.display(d);
        if (d.grade != null) ref = ref.isEmpty() ? d.grade : d.grade + " — " + ref;
        if (!ref.isEmpty()) {
            TextView r = Ui.text(this, "( " + ref + " )", 9.5f, R.color.gold, false);
            r.setTypeface(Ui.naskh(this));
            r.setGravity(Gravity.CENTER);
            r.setMaxLines(2);
            r.setAutoSizeTextTypeUniformWithConfiguration(7, 10, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
            col.addView(r);
        }
        return col;
    }

    /** his cream pill: the check, the words, and the thin bar under them */
    private View progressPill(final Adhkar.Dhikr d) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(row, this, 16, 4, 14, 4);

        LinearLayout words = Ui.column(this);
        words.setGravity(Gravity.CENTER_VERTICAL);

        progressWords = Ui.text(this, "", 12.5f, R.color.brand, false);
        progressWords.setTypeface(Ui.naskh(this));
        progressWords.setGravity(Gravity.CENTER);
        progressWords.setSingleLine(true);
        progressWords.setAutoSizeTextTypeUniformWithConfiguration(8, 12, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        words.addView(progressWords);

        FrameLayout track = new FrameLayout(this);
        track.setBackground(Ui.round(this, R.color.divider, 999));
        progressBar = new View(this);
        progressBar.setBackground(Ui.round(this, R.color.brand, 999));
        track.addView(progressBar, new FrameLayout.LayoutParams(0, Ui.dp(this, 4)));
        Ui.margin(track, this, 6, 3, 6, 0);
        words.addView(track, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 4)));

        row.addView(words, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.i3_check);
        checkIcon.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        checkIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        checkIcon.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        checkIcon.setBackground(Ui.round(this, R.color.brand, 999));
        Ui.margin(checkIcon, this, 8, 0, 0, 0);
        row.addView(checkIcon, new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28)));

        row.setOnClickListener(v -> tap(d));
        return row;
    }

    /** the wide purple button at the bottom: «التالي» */
    private View nextButton(boolean live) {
        TextView cta = Ui.text(this, "التالي", 15, R.color.on_brand, true);
        cta.setTypeface(Ui.naskh(this));
        cta.setGravity(Gravity.CENTER);
        cta.setBackground(Ui.stroked(this, R.color.brand, 999, R.color.gold, 1.5f));
        cta.setAlpha(live ? 1f : 0.45f);
        cta.setEnabled(live);
        cta.setOnClickListener(v -> {
            int t2 = nextDhikr();
            if (t2 >= 0) goTo(t2);
        });
        return cta;
    }

    /** the small cream page button at the foot of his screen, shaped like the one he drew */
    private ImageView pageButton(int icon, boolean live, String label, View.OnClickListener click) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setColorFilter(Ui.color(this, R.color.brand), PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        iv.setBackground(Ui.stroked(this, R.color.surface, 18, R.color.gold, 1.5f));
        iv.setContentDescription(label);
        iv.setAlpha(live ? 1f : 0.4f);
        iv.setEnabled(live);
        iv.setOnClickListener(click);
        return iv;
    }

    /** a round button on his cream page, with a content description so it is not a bare picture */
    private ImageView roundButton(int icon, boolean live, String label, View.OnClickListener click) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setColorFilter(Ui.color(this, R.color.brand), PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        iv.setBackground(Ui.stroked(this, R.color.surface, 999, R.color.gold, 1.5f));
        iv.setContentDescription(label);
        iv.setAlpha(live ? 1f : 0.4f);
        iv.setEnabled(live);
        iv.setOnClickListener(click);
        return iv;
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
