package com.elaraby.hadith;

import android.content.Intent;
import java.util.List;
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
import com.elaraby.hadith.data.AdhkarOrder;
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
    /** "morning" or "evening" for the two lists of the day-and-night chapter; null for all of it */
    public static final String EXTRA_FILTER = "adhkar_filter";

    private int chapterNum = 27;
    private int index = 0;
    private Adhkar.Chapter ch;
    private String titleOverride;
    private RingView ring;
    private TextView countBig;
    private TextView countSub;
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
        String filter = getIntent().getStringExtra(EXTRA_FILTER);
        this.filter = filter;
        // the reader's own order if he sorted this list, otherwise the book's
        items = AdhkarOrder.apply(this, chapterNum, filter, ch.items(filter));
        if (items.isEmpty()) {
            finish();
            return;
        }
        index = Math.max(0, Math.min(items.size() - 1, index));
        setScreen(build(), false);
    }

    private List<Adhkar.Dhikr> items;
    private String filter;

    private android.media.MediaPlayer player;

    /**
     * Plays this card's own recording. A card the dataset has no recording for says so instead of
     * playing its neighbour's: one recitation belongs to one card.
     */
    private void play(Adhkar.Dhikr d) {
        if (d.audio == null) {
            Toast.makeText(this, "لا يوجد تسجيل صوتي لهذا الذكر بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        stop();
        try {
            android.content.res.AssetFileDescriptor afd = getAssets().openFd(d.audio);
            player = new android.media.MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.prepare();
            player.start();
        } catch (Exception e) {
            stop();
            Toast.makeText(this, "تعذّر تشغيل التسجيل", Toast.LENGTH_SHORT).show();
        }
    }

    private void stop() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        stop();
        super.onDestroy();
    }

    private Adhkar.Dhikr item() {
        return items.get(index);
    }

    private String screenTitle() {
        return titleOverride != null ? titleOverride : ch.title;
    }

    // ---- boxes measured from his new 672x1456 template, as fractions of the screen ----
    private static final float[] B_TITLE = {0.215f, 0.028f, 0.570f, 0.050f};
    private static final float[] B_ARCH = {0.095f, 0.312f, 0.810f, 0.155f};
    private static final float[] B_RING = {0.3215f, 0.5345f, 0.357f, 0.165f};
    /** no count: the words take the ring's height too, stopping just above the button row */
    private static final float[] B_ARCH_WIDE = {0.095f, 0.312f, 0.810f, 0.245f};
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

        // a card the book gives no count for carries no ring at all: the ring's space goes to
        // the words, down to the button row. Drawing an empty ring would invent a counter.
        boolean hasCount = d.target > 0;
        frame.add(archText(d), hasCount ? B_ARCH : B_ARCH_WIDE);

        if (hasCount) {
            ring = new RingView(this);
            ring.setPalette(R.color.gold_soft, R.color.brand);
            ring.setOnClickListener(v -> tap(d));
            frame.add(ring, B_RING);
            frame.add(countText(d), B_RING);
        }

        frame.add(roundButton(R.drawable.i3_volume_on, true, "استمع للذكر", v -> play(d)), B_LISTEN);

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

    /** the number inside his ring, drawn as text on top of the arc so it never lands on a glyph edge */
    private View countText(final Adhkar.Dhikr d) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        countBig = Ui.text(this, "", 30, R.color.num_ink, true);
        countBig.setGravity(Gravity.CENTER);
        countBig.setSingleLine(true);
        countBig.setAutoSizeTextTypeUniformWithConfiguration(16, 40, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        col.addView(countBig);
        countSub = Ui.text(this, "", 13, R.color.text_secondary, false);
        countSub.setTypeface(Ui.naskh(this));
        countSub.setGravity(Gravity.CENTER);
        col.addView(countSub);
        col.setOnClickListener(v -> tap(d));
        return col;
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

    /** his cream pill: the words inside it, the thin bar under them, the check at its end */
    private View progressPill(final Adhkar.Dhikr d) {
        FrameLayout pill = new FrameLayout(this);

        progressWords = Ui.text(this, "", 12f, R.color.brand, false);
        progressWords.setTypeface(Ui.naskh(this));
        progressWords.setGravity(Gravity.CENTER);
        progressWords.setSingleLine(true);
        progressWords.setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.leftMargin = Ui.dp(this, 40);
        wlp.rightMargin = Ui.dp(this, 40);
        wlp.gravity = Gravity.CENTER;
        pill.addView(progressWords, wlp);

        FrameLayout track = new FrameLayout(this);
        track.setBackground(Ui.round(this, R.color.divider, 999));
        progressBar = new View(this);
        progressBar.setBackground(Ui.round(this, R.color.brand, 999));
        track.addView(progressBar, new FrameLayout.LayoutParams(0, Ui.dp(this, 4)));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 4));
        tlp.leftMargin = Ui.dp(this, 46);
        tlp.rightMargin = Ui.dp(this, 46);
        tlp.gravity = Gravity.BOTTOM;
        tlp.bottomMargin = Ui.dp(this, 6);
        pill.addView(track, tlp);

        checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.i3_check);
        checkIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        checkIcon.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        checkIcon.setBackground(Ui.round(this, R.color.brand, 999));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                Ui.dp(this, 30), Ui.dp(this, 30));
        clp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        clp.rightMargin = Ui.dp(this, 8);
        pill.addView(checkIcon, clp);

        pill.setOnClickListener(v -> tap(d));
        return pill;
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
        if (target < 0 || target >= items.size()) return;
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
        for (int i = index + 1; i < items.size(); i++) {
            if (!items.get(i).isInstruction()) return i;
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
        if (progressWords == null) return;
        int done = Adhkar.Progress.taps(this, d.id);
        boolean finished = Adhkar.Progress.done(this, d);
        if (d.target > 0) {
            if (ring != null) ring.set(done, d.target);
            // the number is its own text on top of the ring; his screen opens on ١, never on ٠
            if (ring != null) ring.setCustom("", "");
            if (countBig != null) {
                countBig.setText(Digits.ar(Math.max(1, done)));
                countSub.setText("من " + Digits.ar(d.target));
            }
            progressWords.setText("تم التسبيح " + Digits.ar(done) + " مرة من "
                    + Digits.ar(d.target));
            float share = Math.min(1f, done / (float) d.target);
            setBar(share);
        } else {
            progressWords.setText(finished ? "تمّ" : "اضغط لتُتمّ الذكر");
            setBar(finished ? 1f : 0f);
        }
        if (checkIcon != null) checkIcon.setAlpha(finished ? 1f : 0.55f);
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
