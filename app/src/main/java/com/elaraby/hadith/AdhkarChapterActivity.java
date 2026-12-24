package com.elaraby.hadith;

import android.app.AlertDialog;
import android.content.Intent;
import java.util.List;
import android.graphics.Canvas;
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
import com.elaraby.hadith.ui.BeadRing;
import com.elaraby.hadith.ui.RingView;
import com.elaraby.hadith.ui.TopCropImage;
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
    /** true when the reader started the run from the start of the list: the chain keeps going */
    public static final String EXTRA_AUTOPLAY = "adhkar_autoplay";
    /** "morning" or "evening" for the two lists of the day-and-night chapter; null for all of it */
    public static final String EXTRA_FILTER = "adhkar_filter";
    /** الذكر اللي بيتشغّل، لما المستخدم يدوس على إشعار التشغيل */
    public static final String EXTRA_ID = "adhkar_id";

    private int chapterNum = 27;
    private int index = 0;
    private Adhkar.Chapter ch;
    private String titleOverride;
    private RingView ring;
    private BeadRing beads;
    private ImageView listenIcon;
    private boolean doneCardShown;
    private boolean playing;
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
        String openId = getIntent().getStringExtra(EXTRA_ID);
        if (openId != null) {
            for (int k = 0; k < items.size(); k++) {
                if (openId.equals(items.get(k).id)) { index = k; break; }
            }
        }
        index = Math.max(0, Math.min(items.size() - 1, index));
        // the file keeps the app's bottom bar on this screen too
        setScreen(build(), true);
        android.content.IntentFilter rf = new android.content.IntentFilter();
        rf.addAction(com.elaraby.hadith.daily.AdhkarPlayService.ACTION_AT);
        rf.addAction(com.elaraby.hadith.daily.AdhkarPlayService.ACTION_STATE);
        rf.addAction(com.elaraby.hadith.daily.AdhkarPlayService.ACTION_DONE);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(playRx, rf, android.content.Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(playRx, rf);
        }
        if (getIntent().getBooleanExtra(EXTRA_AUTOPLAY, false)) {
            // a continuous run hands over from the previous record: this one starts by itself
            getWindow().getDecorView().post(() -> {
                if (!isFinishing()) {
                    // the screen takes the run's real state from the service: which record is
                    // playing and whether anything is playing at all
                    boolean run = com.elaraby.hadith.daily.AdhkarPlayService.running;
                    setListening(run);
                    String live = com.elaraby.hadith.daily.AdhkarPlayService.currentId;
                    if (run && live != null && !live.equals(item().id)) {
                        for (int k = 0; k < items.size(); k++) {
                            if (live.equals(items.get(k).id)) { goTo(k); break; }
                        }
                    }
                }
            });
        }
    }

    private List<Adhkar.Dhikr> items;
    private String filter;

    private android.media.MediaPlayer player;
    /** how many times the current record's own file has been played in this run */
    private int played = 0;
    /** the continuous run: after the record's repetitions, the next record plays by itself */
    private boolean chaining = false;
    private TextView listenLabel;

    /**
     * Plays this card's own recording. A card the dataset has no recording for says so instead of
     * playing its neighbour's: one recitation belongs to one card.
     */
    private void play(Adhkar.Dhikr d) {
        play(d, false);
    }

    /**
     * @param chain true when this record is part of the continuous run: it repeats by its own
     *              count and then hands over to the next record in the order the reader set
     */
    private void play(final Adhkar.Dhikr d, final boolean chain) {
        if (d.audioFor(filter) == null) {
            Toast.makeText(this, "لا يوجد تسجيل صوتي لهذا الذكر بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!d.hasAudioFor(filter)) {
            Toast.makeText(this, "التسجيل المتاح لصيغة الصباح، وصيغة المساء لا تسجيل لها بعد",
                    Toast.LENGTH_LONG).show();
            return;
        }
        chaining = chain;
        played = 0;
        // playback runs in the foreground service, so it survives leaving the app, a locked
        // screen and the app being swept out of recents, and it has its own stop action
        stop();                              // any leftover local player
        Intent svc = new Intent(this, com.elaraby.hadith.daily.AdhkarPlayService.class);
        if (filter != null) svc.putExtra("filter", filter);
        svc.putExtra("start_id", d.id);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
        setListening(true);
    }

    /** the service says which record it is on: the screen follows it */
    private final android.content.BroadcastReceiver playRx = new android.content.BroadcastReceiver() {
        @Override public void onReceive(android.content.Context c, Intent i) {
            if (i == null) return;
            if (com.elaraby.hadith.daily.AdhkarPlayService.ACTION_AT.equals(i.getAction())) {
                String id = i.getStringExtra("id");
                if (id == null) return;
                for (int k = 0; k < items.size(); k++) {
                    if (id.equals(items.get(k).id) && k != index) { goTo(k); return; }
                }
            } else if (com.elaraby.hadith.daily.AdhkarPlayService.ACTION_DONE.equals(i.getAction())) {
                showDoneCard();
            } else if (com.elaraby.hadith.daily.AdhkarPlayService.ACTION_STATE.equals(i.getAction())) {
                setListening(i.getBooleanExtra("playing", false));
            }
        }
    };

    private void startFile(final Adhkar.Dhikr d, final boolean chain) {
        if (d.audioFor(filter) == null) {
            Toast.makeText(this, "لا يوجد تسجيل صوتي لهذا الذكر بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!d.hasAudioFor(filter)) {
            Toast.makeText(this, "التسجيل المتاح لصيغة الصباح، وصيغة المساء لا تسجيل لها بعد",
                    Toast.LENGTH_LONG).show();
            return;
        }
        stop();
        try {
            android.content.res.AssetFileDescriptor afd = getAssets().openFd(d.audioFor(filter));
            player = new android.media.MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.prepare();
            float sp = ThemeManager.speed(this);
            player.start();
            // set after start(): on several devices PlaybackParams handed over before start() is
            // dropped, which is why the speed setting looked like it did nothing
            if (android.os.Build.VERSION.SDK_INT >= 23 && Math.abs(sp - 1f) > 0.01f) {
                player.setPlaybackParams(new android.media.PlaybackParams()
                        .setSpeed(sp).setPitch(1f));
            }
            if (chain) {
                final int want = Math.max(1, d.target);
                player.setOnCompletionListener(mp -> {
                    played++;
                    if (played < want) {
                        try {
                            mp.seekTo(0);
                            mp.start();
                        } catch (Exception ignored) {
                            startFile(d, true);
                        }
                        return;
                    }
                    int next = nextDhikr();
                    if (next >= 0) {
                        goTo(next, true);
                    } else {
                        chaining = false;
                        setListening(false);
                    }
                });
                setListening(true);
            }
        } catch (Exception e) {
            stop();
            Toast.makeText(this, "تعذّر تشغيل التسجيل", Toast.LENGTH_SHORT).show();
        }
    }

    /** the card says which record is being recited right now */
    private void setListening(boolean on) {
        playing = on;
        if (listenIcon != null) {
            // the same button turns into a stop while the recitation runs
            listenIcon.setImageResource(on ? R.drawable.i3_stop : R.drawable.i3_volume_on);
        }
        if (listenLabel != null) {
            listenLabel.setText(on ? "يُشغَّل الآن" : "استمع للذكر");
            listenLabel.setTextColor(Ui.color(this, on ? R.color.gold_deep : R.color.brand));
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
        try { unregisterReceiver(playRx); } catch (Throwable ignored) { }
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

    /**
     * The card as mrg-089 draws it: the library's header art, the section title on the ground, one
     * thin gold-bordered card with the dhikr large in it and the source along its bottom edge,
     * «استمع للذكر» and «مشاركة» either side of the bead counter, then «التالي» and «السابق».
     */
    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackground(Ui.paper(this));
        final Adhkar.Dhikr d = item();

        // the file's art window: 330 of the 1456 frame, top-aligned at the art's own scale
        android.widget.FrameLayout hero = new android.widget.FrameLayout(this);
        hero.setClipChildren(true);
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.header_real);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        int artW = 1920, artH = 1000;
        android.graphics.drawable.Drawable ad = art.getDrawable();
        if (ad != null && ad.getIntrinsicWidth() > 0) {
            artW = ad.getIntrinsicWidth();
            artH = ad.getIntrinsicHeight();
        }
        int naturalH = Math.round(getResources().getDisplayMetrics().widthPixels
                * (float) artH / artW);
        hero.addView(art, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, naturalH, Gravity.TOP));
        View fade = new View(this);
        int bg = Ui.color(this, R.color.bg);
        fade.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bg & 0x00FFFFFF, bg}));
        hero.addView(fade, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 53), Gravity.BOTTOM));
        int hh = getResources().getDisplayMetrics().heightPixels;
        // the frame: hero, title bar, card, bead row and pills must all sit above the bottom bar.
        // On a screen shorter than the file's 851dp the CARD gives the room back, never the type.
        int navPx = Math.round(Ui.dp(this, 65));
        int heroPx = Math.round(hh * 330f / 1456f);
        int titlePx = Ui.dp(this, 45);
        int cardTopPx = Ui.dp(this, 10);
        // the ring's own box must also hold the tassel that hangs past the beads (the tassel's
        // top sits at 0.862 of the box), so the box carries 8% more than the ring's budget
        int ringPx = Math.round(hh * 240f / 1456f * 1.08f);
        int crowPx = ringPx + Ui.dp(this, 12);
        int ctasPx = Math.round(Ui.dp(this, 30.4f)) + Ui.dp(this, 7);
        int slackPx = Ui.dp(this, 16);   // a real margin, so the pill row can never be clipped
        // his rule for a frame that will not fit: the header art gives height first, never a row,
        // an icon, a title or the reading type
        int room = hh - navPx - titlePx - cardTopPx - crowPx - ctasPx - slackPx;
        heroPx = Math.max(Ui.dp(this, 56),
                Math.min(heroPx, room - Math.round(hh * 560f / 1456f)));
        int cardPx = Math.min(Math.round(hh * 560f / 1456f), room - heroPx);
        cardPx = Math.max(cardPx, Ui.dp(this, 140));
        page.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, heroPx));

        // the file's title bar: Amiri at 52px of the 672 frame (30.4dp), centred across the page
        TextView title = Ui.text(this, screenTitle(), 30.4f, R.color.header_title, true);
        title.setTypeface(Ui.title(this));
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        title.setAutoSizeTextTypeUniformWithConfiguration(18, 31, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        // the file's title bar block is 45dp tall (hero 193 + 45 + 10 margin = the card at 248dp)
        title.setLineSpacing(0, 1f);
        Ui.pad(title, this, 24, 0, 24, 0);
        // a floor, not a fixed height: at his larger font the 45dp bar cut the title's descenders
        title.setMinimumHeight(titlePx);
        page.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- one card: thin gold border, the dhikr large, the source along its bottom edge ----
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 15));
        Ui.pad(card, this, 15, 13, 15, 9);
        card.addView(archText(d), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View hair = new View(this);
        hair.setBackgroundColor(Ui.color(this, R.color.divider));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1)));
        hlp.setMargins(0, Ui.dp(this, 9), 0, Ui.dp(this, 7));
        card.addView(hair, hlp);

        LinearLayout src = Ui.row(this);
        src.setGravity(Gravity.CENTER_VERTICAL);
        ImageView chev = new ImageView(this);
        chev.setImageResource(R.drawable.ic_back);
        chev.setRotation(270f);
        chev.setColorFilter(Ui.color(this, R.color.text_muted), PorterDuff.Mode.SRC_IN);
        src.addView(chev, new LinearLayout.LayoutParams(Ui.dp(this, 11), Ui.dp(this, 11)));
        TextView lbl = Ui.text(this, "المصدر", 8, R.color.brand, true);
        lbl.setTypeface(Ui.naskh(this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        src.addView(lbl, llp);
        final String fullRef = d.reference == null ? "" : d.reference.trim();
        final String shownRef = com.elaraby.hadith.data.ReferenceText.display(d);
        final String dialogText = (d.grade == null || d.grade.isEmpty())
                ? fullRef : d.grade + " — " + fullRef;
        TextView ref = Ui.text(this, shownRef, 8, R.color.text_secondary, false);
        ref.setTypeface(Ui.naskh(this));
        ref.setGravity(Gravity.START);
        ref.setSingleLine(true);
        ref.setEllipsize(android.text.TextUtils.TruncateAt.END);
        src.addView(ref, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        src.setOnClickListener(v -> {
            if (dialogText.isEmpty()) return;
            new android.app.AlertDialog.Builder(this)
                    .setMessage(dialogText)
                    .setPositiveButton("حسنًا", null)
                    .show();
        });
        card.addView(src);

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cardPx);
        clp.setMargins(Ui.dp(this, 14), cardTopPx, Ui.dp(this, 14), 0);
        page.addView(ornaments(card), clp);

        // ---- listen | the bead counter | share ----
        LinearLayout crow = Ui.row(this);
        crow.setGravity(Gravity.CENTER_VERTICAL);
        // the tassel is drawn past the ring's own box: the row keeps room for it and neither the
        // row nor the page clips it
        crow.setClipChildren(false);
        crow.setClipToPadding(false);
        page.setClipChildren(false);
        Ui.pad(crow, this, 13, 8, 13, 4 + Math.round(ringPx * 0.13f / getResources().getDisplayMetrics().density));
        crow.addView(sideButton(R.drawable.i3_share, "مشاركة", v -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, d.textFor(filter).trim());
            startActivity(Intent.createChooser(send, "مشاركة الذكر"));
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        beads = new BeadRing(this);
        beads.setOnClickListener(v -> tap(d));
        beads.setLongClickable(true);
        beads.setOnLongClickListener(v -> { resetOne(d); return true; });
        // the number sits ON the ring: countText was written but never added to the frame, so the
        // counter showed only «اضغط للعد» and no number ever appeared
        android.widget.FrameLayout ringBox = new android.widget.FrameLayout(this);
        // the ring used to sit on the card's bottom edge; it keeps its own gap now
        ringBox.setPadding(0, Ui.dp(this, 6), 0, 0);
        ringBox.addView(beads, new android.widget.FrameLayout.LayoutParams(ringPx, ringPx));
        ringBox.addView(countText(d, ringPx));
        crow.addView(ringBox, new LinearLayout.LayoutParams(ringPx, ringPx));

        crow.addView(sideButton(R.drawable.i3_volume_on, "استمع للذكر", v -> {
                    // the service is the truth: after a missed broadcast the screen's own flag can
                    // say "stopped" while a recitation runs, and a second start then stacked a
                    // second voice on the first
                    if (playing || com.elaraby.hadith.daily.AdhkarPlayService.running) {
                        chaining = false;
                        stop();
                        Intent stopSvc = new Intent(AdhkarChapterActivity.this,
                                com.elaraby.hadith.daily.AdhkarPlayService.class);
                        stopSvc.setAction("stop");
                        startService(stopSvc);
                        setListening(false);
                    } else {
                        play(d, true);
                    }
                }),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(crow);

        // إسناد التسجيلات: رخصة OpenDua (CC BY 4.0) توجب ذكر القارئ والمصدر
        TextView credit = new TextView(this);
        credit.setText("التسجيلات: محمد جمعة — أوبن دُعاء · رخصة المشاع الإبداعي ٤٫٠");
        credit.setTextSize(11f);
        credit.setGravity(Gravity.CENTER);
        credit.setTextColor(Ui.color(this, R.color.text_muted));
        Ui.pad(credit, this, 14, 6, 14, 2);
        page.addView(credit);


        // ---- «التالي» and «السابق», both outlined ----
        LinearLayout ctas = Ui.row(this);
        Ui.pad(ctas, this, 14, 1, 14, 6);
        boolean hasNext = nextDhikr() >= 0;
        View prev = cta("السابق", 180f, false);
        prev.setAlpha(index > 0 ? 1f : 0.45f);
        prev.setOnClickListener(v -> go(-1));
        View next = cta("التالي", 0f, true);
        next.setAlpha(hasNext ? 1f : 0.45f);
        next.setOnClickListener(v -> {
            int t = nextDhikr();
            if (t >= 0) goTo(t);
        });
        // the file puts «السابق» on the reading-right, «التالي» on the left
        // a floor, not a fixed height: at his bold/larger font a 30.4dp pill cut «السابق»/«التالي»
        int pillH = Math.round(Ui.dp(this, 30.4f));
        prev.setMinimumHeight(pillH);
        next.setMinimumHeight(pillH);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        plp.setMarginEnd(Ui.dp(this, 7));
        // his own order, overriding the file: «التالي» on the reading-right, «السابق» on the left
        ctas.addView(next, plp);
        // zeroing the whole list, a small pill between the two, so it is always on screen
        LinearLayout clearAll = Ui.row(this);
        clearAll.setGravity(Gravity.CENTER);
        clearAll.setBackground(Ui.stroked(this, R.color.bg, 10.5f, R.color.gold_edge, 1.17f));
        clearAll.setMinimumHeight(pillH);
        Ui.pad(clearAll, this, 9, 3, 9, 3);
        TextView clearT = Ui.text(this, "تصفير", 12, R.color.brand, true);
        clearT.setTypeface(Ui.naskh(this));
        clearAll.addView(clearT);
        clearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setMessage("تصفير كل عدّادات هذا الباب؟")
                    .setNegativeButton("إلغاء", null)
                    .setPositiveButton("تصفير", (dd, w) -> resetAll())
                    .show();
        });
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clrLp.setMarginEnd(Ui.dp(this, 7));
        ctas.addView(clearAll, clrLp);
        ctas.addView(prev, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // the pills are anchored to the bottom of the frame, so no amount of content above can
        // ever push them under the bar again; the column above stops where they begin
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.addView(page, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.setPadding(0, 0, 0, ctasPx);
        android.widget.FrameLayout.LayoutParams fp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        root.addView(ctas, fp);
        // the pills take their natural height, so the page above them is padded with the height
        // they actually end up with, whatever the font does
        ctas.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int h = v.getHeight();
            if (h > 0 && page.getPaddingBottom() != h) {
                page.setPadding(0, 0, 0, h);
            }
        });

        refresh(d);
        hintOnce();
        return root;
    }

    /** the circle-and-label button the mockup puts either side of the beads */
    private View sideButton(int icon, String label, View.OnClickListener click) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // he asked for a bigger glyph inside the same kind of disc: 36dp of art in a 50dp circle
        iv.setPadding(Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7), Ui.dp(this, 7));
        iv.setBackground(Ui.stroked(this, R.color.surface, 999, R.color.gold_edge, 1));
        col.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));
        TextView t = Ui.text(this, label, 10, R.color.brand, true);
        t.setTypeface(Ui.naskh(this));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        if (listenLabel == null && "استمع للذكر".equals(label)) { listenLabel = t; listenIcon = iv; }
        Ui.margin(t, this, 0, 4, 0, 0);
        col.addView(t);
        col.setOnClickListener(click);
        return col;
    }


    /** the file's corner hook and dot: 13px box at 7px inset, 42% gold, one rotation per corner */
    private android.widget.FrameLayout ornaments(View inner) {
        android.widget.FrameLayout host = new android.widget.FrameLayout(this);
        host.addView(inner, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int[] grav = {Gravity.TOP | Gravity.RIGHT, Gravity.BOTTOM | Gravity.RIGHT,
                Gravity.BOTTOM | Gravity.LEFT, Gravity.TOP | Gravity.LEFT};
        float[] rot = {0f, 90f, 180f, 270f};
        for (int i = 0; i < 4; i++) {
            OrnView o = new OrnView(this);
            o.setAlpha(0.42f);
            o.setRotation(rot[i]);
            android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(
                    Ui.dp(this, 8), Ui.dp(this, 8));
            p.gravity = grav[i];
            int m = Ui.dp(this, 4);
            p.setMargins(m, m, m, m);
            host.addView(o, p);
        }
        return host;
    }

    /** the file's corner flourish: a rounded hook and a dot in a 26x26 box */
    private static class OrnView extends View {
        private final android.graphics.Paint p =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        OrnView(android.content.Context c) {
            super(c);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setColor(Ui.color(c, R.color.gold));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float k = getWidth() / 26f;
            p.setStrokeWidth(1.7f * k);
            path.reset();
            path.moveTo(2 * k, 24 * k);
            path.lineTo(2 * k, 9 * k);
            path.quadTo(2 * k, 2 * k, 9 * k, 2 * k);
            path.lineTo(24 * k, 2 * k);
            cv.drawPath(path, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            cv.drawCircle(7 * k, 7 * k, 1.7f * k, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
        }
    }

    /** the file's pill: a gold hairline at 2px, Amiri at 24px, and a chevron pointing the way it goes */
    private View cta(String label, float chevRotation, boolean chevFirst) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Ui.stroked(this, R.color.bg, 10.5f, R.color.gold_edge, 1.17f));
        TextView t = Ui.text(this, label, 14, R.color.brand, true);
        t.setTypeface(Ui.title(this));
        if (!chevFirst) box.addView(t);
        ImageView chev = new ImageView(this);
        chev.setImageResource(R.drawable.ic_back);
        chev.setRotation(chevRotation);
        chev.setColorFilter(Ui.color(this, R.color.brand), PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                Ui.dp(this, 11.7f), Ui.dp(this, 11.7f));
        if (chevFirst) cp.setMarginEnd(Ui.dp(this, 4.7f));
        else cp.setMarginStart(Ui.dp(this, 4.7f));
        box.addView(chev, cp);
        if (chevFirst) box.addView(t);
        return box;
    }

    /** the number inside his ring, drawn as text on top of the arc so it never lands on a glyph edge */
    private View countText(final Adhkar.Dhikr d, int ringPx) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        float dDp = ringPx / getResources().getDisplayMetrics().density;
        // sized from the ring itself, not from the font setting: the number and its line have to
        // fit inside the beads at every ring size and every font the reader uses
        // one line that always reads as numbers: «٠ من ٢٥». A lone ٠ in this face is a dot, and a
        // lone ١ is a stroke, so the count is written out with its target beside it.
        int cw = Math.round(ringPx * 0.74f);
        countBig = Ui.text(this, "", Math.max(8f, dDp * 0.115f), R.color.num_ink, true);
        countBig.setGravity(Gravity.CENTER);
        countBig.setSingleLine(true);
        countBig.setIncludeFontPadding(false);
        col.addView(countBig, new LinearLayout.LayoutParams(cw, ViewGroup.LayoutParams.WRAP_CONTENT));
        countSub = Ui.text(this, "", Math.max(7f, dDp * 0.078f), R.color.text_secondary, false);
        countSub.setTypeface(Ui.naskh(this));
        countSub.setGravity(Gravity.CENTER);
        countSub.setSingleLine(true);
        countSub.setIncludeFontPadding(false);
        countSub.setVisibility(View.GONE);
        col.addView(countSub, new LinearLayout.LayoutParams(cw, ViewGroup.LayoutParams.WRAP_CONTENT));
        android.widget.FrameLayout.LayoutParams clp = new android.widget.FrameLayout.LayoutParams(
                cw, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        clp.topMargin = -Math.round(ringPx * 0.02f);
        col.setLayoutParams(clp);
        col.setOnClickListener(v -> tap(d));
        col.setOnLongClickListener(v -> { resetOne(d); return true; });
        return col;
    }

    /** the dhikr inside his cream arch, sized so the longest record in the book still fits */
    private View archText(final Adhkar.Dhikr d) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER);
        Ui.pad(col, this, 10, 6, 10, 4);

        // the file's reading type: Naskh at 40px of the 672 frame (23.4dp), line box 1.7
        TextView text = Ui.text(this, d.textFor(filter).trim(),
                23.4f * ThemeManager.readingFactor(this), R.color.text_primary, true);
        text.setTypeface(Ui.naskh(this));
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(0, 1.7f);
        text.setAutoSizeTextTypeUniformWithConfiguration(9, 24, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        col.addView(text, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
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
    /** said once, the first time a card is opened: a long press zeroes the counter */
    private void hintOnce() {
        android.content.SharedPreferences sp =
                getSharedPreferences("adhkar_hints", MODE_PRIVATE);
        if (sp.getBoolean("reset_seen", false)) return;
        sp.edit().putBoolean("reset_seen", true).apply();
        getWindow().getDecorView().postDelayed(() ->
                Toast.makeText(this, "ضغطة مطوّلة على الحلقة تصفّر عدّاد الذكر", Toast.LENGTH_LONG).show(), 600);
    }

    /** a long press on the ring: this record back to zero, this list only */
    private void resetOne(Adhkar.Dhikr d) {
        Adhkar.Progress.reset(this, scope(), d);
        refresh(d);
        Toast.makeText(this, "تم تصفير عدّاد الذكر", Toast.LENGTH_SHORT).show();
    }

    /** the small «تصفير» button: every counter in this list back to zero */
    private void resetAll() {
        Adhkar.Progress.resetScope(this, scope(), items);
        doneCardShown = false;
        goTo(index);
    }

    /** this screen's list: صباح and مساء keep their own counters even for the same record */
    private String scope() {
        return filter != null ? filter : ("ch" + chapterNum);
    }

    private void tap(Adhkar.Dhikr d) {
        if (d.isInstruction()) return;
        boolean wasDone = Adhkar.Progress.done(this, scope(), d);
        Adhkar.Progress.tap(this, scope(), d);
        refresh(d);
        if (!wasDone && Adhkar.Progress.done(this, scope(), d) && allDone()) showDoneCard();
        if (!wasDone && Adhkar.Progress.done(this, scope(), d) && !advancing) {
            advancing = true;
            beat.postDelayed(() -> {
                advancing = false;
                int next = nextDhikr();
                if (next >= 0) goTo(next);
            }, BEAT_MS);
        }
    }

    /** every record in this list has reached its own count */
    private boolean allDone() {
        for (Adhkar.Dhikr it : items) {
            if (it.isInstruction()) continue;
            if (!Adhkar.Progress.done(this, scope(), it)) return false;
        }
        return true;
    }

    /**
     * «تم بفضل الله» over the page once the last record is finished: the same gold on the same
     * card shape, so it reads as part of the book and not as a system popup.
     */
    private void showDoneCard() {
        if (doneCardShown) return;
        doneCardShown = true;
        com.elaraby.hadith.notify.Notifier.adhkarDone(this, titleOverride);
        android.widget.FrameLayout root = findViewById(android.R.id.content);
        if (root == null) return;

        android.widget.FrameLayout dim = new android.widget.FrameLayout(this);
        dim.setBackgroundColor(0xB3000000);
        dim.setOnClickListener(v -> { });

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.gradient(this, R.color.daily_grad_start, R.color.daily_grad_end, 26, true));
        card.setElevation(Ui.dp(this, 6));
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(card, this, 24, 22, 24, 20);

        TextView head = Ui.text(this, "تم بفضل الله", 24, R.color.brand_deep, true);
        head.setGravity(Gravity.CENTER);
        card.addView(head);

        TextView line = Ui.text(this, titleOverride == null || titleOverride.isEmpty()
                ? "أتممت أذكارك اليوم" : "أتممت " + titleOverride, 14, R.color.text_secondary, false);
        line.setTypeface(Ui.naskh(this));
        line.setGravity(Gravity.CENTER);
        Ui.margin(line, this, 0, 8, 0, 0);
        card.addView(line);

        TextView ok = Ui.text(this, "حسنًا", 15, R.color.on_brand, true);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(Ui.round(this, R.color.brand, 22));
        ok.setPadding(Ui.dp(this, 28), Ui.dp(this, 10), Ui.dp(this, 28), Ui.dp(this, 10));
        Ui.margin(ok, this, 0, 16, 0, 0);
        ok.setOnClickListener(v -> root.removeView(dim));
        card.addView(ok);

        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                Math.min(Ui.dp(this, 300), (int) (getResources().getDisplayMetrics().widthPixels * 0.82f)),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        dim.addView(card, lp);
        root.addView(dim, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** The next record a reader would say; -1 at the end of the chapter, where nothing wraps. */
    private int nextDhikr() {
        for (int i = index + 1; i < items.size(); i++) {
            if (!items.get(i).isInstruction()) return i;
        }
        return -1;
    }

    private void goTo(int target) {
        goTo(target, false);
    }

    private void goTo(int target, boolean autoplay) {
        Intent i = new Intent(this, AdhkarChapterActivity.class);
        i.putExtra(EXTRA_CHAPTER, chapterNum);
        i.putExtra(EXTRA_INDEX, target);
        i.putExtra(EXTRA_AUTOPLAY, autoplay);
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
        if (progressWords == null && beads == null) return;
        int done = Adhkar.Progress.taps(this, scope(), d.id);
        boolean finished = Adhkar.Progress.done(this, scope(), d);
        if (d.target > 0) {
            if (ring != null) ring.set(done, d.target);
            // the number is its own text on top of the ring; his screen opens on ١, never on ٠
            if (ring != null) ring.setCustom("", "");
            // the ring, the number and the line say the same thing: before the first tap the
            // ring shows what the card asks for and its arc is empty, never a part-filled lie
            // the ring itself carries no words now: the number and its line are the counter
            if (beads != null) beads.set(done, d.target, "");
            if (countBig != null) {
                // «٠» ثم «من ٢٥»: a bare ١ in this face is a single stroke and reads as a line
                countBig.setText(done >= d.target
                        ? "تم"
                        : Digits.ar(done) + " من " + Digits.ar(d.target));
            }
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
