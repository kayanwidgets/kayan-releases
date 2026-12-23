package com.elaraby.hadith;

import android.app.AlertDialog;
import android.graphics.PorterDuff;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.content.res.Configuration;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.elaraby.hadith.tasbih.BeadRing;
import com.elaraby.hadith.tasbih.Dhikr;
import com.elaraby.hadith.tasbih.Glyph;
import com.elaraby.hadith.tasbih.TasbihStore;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

import java.util.List;

/** The normal tasbih, laid out in the order of his design sheet. */
public class TasbihActivity extends BaseActivity {

    private TasbihStore store;
    private List<Dhikr> adhkar;

    private TextView dhikrText;
    private TextView percentView;
    private ProgressBar progress;
    private BeadRing ring;
    private LinearLayout goals;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new TasbihStore(this);
        adhkar = Dhikr.all(store.customJson());
        setScreen(build(), false);
        refresh();
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.color(this, R.color.bg));

        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(0x00000000);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        // The page is sized to the screen, so this container is only a safety net. It must never
        // move on its own: a tapped button asking to be brought into view is what shifted the
        // header up under the status bar.
        scroll.setFocusable(false);
        scroll.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        scroll.setOverScrollMode(android.view.View.OVER_SCROLL_NEVER);
        scroll.addView(page, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(bar, this, 14, 12, 14, 6);
        ImageView gear = Ui.icon(this, R.drawable.i3_settings, 34);
        gear.setOnClickListener(v -> showSettings());

        ImageView back = Ui.icon(this, R.drawable.ic_back, 24);
        back.setRotation(180f);
        back.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        FrameLayout backWrap = new FrameLayout(this);
        backWrap.setBackground(Ui.round(this, R.color.brand, 22));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
        blp.gravity = Gravity.CENTER;
        backWrap.addView(back, blp);
        backWrap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        backWrap.setOnClickListener(v -> finish());

        TextView title = Ui.text(this, "السبحة الإلكترونية", 17, R.color.brand, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        title.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(title, this, 18, 10, 18, 10);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMarginStart(Ui.dp(this, 10));
        tp.setMarginEnd(Ui.dp(this, 10));
        bar.addView(gearSlot(backWrap));
        bar.addView(title, tp);
        bar.addView(gear);

        page.addView(bar);

        // The header must clear the status bar whatever the window does.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0;
            if (Build.VERSION.SDK_INT >= 20) top = insets.getSystemWindowInsetTop();
            int base = Ui.dp(TasbihActivity.this, 12);
            int want = base + top;
            if (bar.getPaddingTop() != want) bar.setPadding(bar.getPaddingLeft(), want,
                    bar.getPaddingRight(), bar.getPaddingBottom());
            return insets;
        });

        LinearLayout pill = Ui.row(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(Ui.goldFrame(this, R.color.surface, 22));
        Ui.pad(pill, this, 16, 12, 16, 12);
        dhikrText = Ui.text(this, "", 15, R.color.text_primary, true);
        dhikrText.setTypeface(Ui.naskh(this));
        pill.addView(dhikrText, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pill.addView(Ui.text(this, "▾", 16, R.color.brand, true));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.setMarginStart(Ui.dp(this, 18));
        plp.setMarginEnd(Ui.dp(this, 18));
        plp.topMargin = Ui.dp(this, 6);
        page.addView(pill, plp);
        pill.setOnClickListener(v -> pickDhikr());

        // The ring keeps the mockup's proportion of the screen on every device: 74% of the
        // window width, clamped. It must not depend on how tall the scrolling page happens to be,
        // which is what made it shrink to its floor on a phone with bold text.
        int wdp = getResources().getConfiguration().screenWidthDp;
        int hdp = getResources().getConfiguration().screenHeightDp;
        // Everything above and below the ring is chrome of a known height; the ring takes what is
        // left so the page fits the screen and never has to scroll. Bigger text, smaller ring.
        float fs = com.elaraby.hadith.ui.TasbihChrome.fontScale(this);
        int chromeDp = Math.round(380 + (fs - 1f) * 150f);
        int byHeight = hdp - chromeDp - 132;
        int ringDp = Math.max(170, Math.min(300, Math.min(byHeight, Math.round(wdp * 0.74f))));
        FrameLayout slot = new FrameLayout(this);
        page.addView(slot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, ringDp + 132)));

        FrameLayout counter = new FrameLayout(this);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        clp.gravity = Gravity.CENTER;
        slot.addView(counter, clp);

        ring = new BeadRing(this);
        ring.setDark(isNight());
        final FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                Ui.dp(this, ringDp), Ui.dp(this, ringDp));
        rlp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.TOP;
        counter.addView(ring, rlp);

        LinearLayout tapBtn = Ui.column(this);
        tapBtn.setGravity(Gravity.CENTER);
        tapBtn.setBackground(goldTapButton());
        tapBtn.setElevation(Ui.dp(this, 6));
        tapBtn.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 18));
        tapBtn.addView(Glyph.tapHand(this, Ui.color(this, R.color.on_brand)),
                new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 28)));
        TextView tap = Ui.text(this, "تسبيح", 15, R.color.on_brand, true);
        tap.setGravity(Gravity.CENTER);
        Ui.margin(tap, this, 0, 3, 0, 0);
        tapBtn.addView(tap);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 120));
        tlp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        tlp.bottomMargin = Ui.dp(this, 0);
        counter.addView(tapBtn, tlp);
        tapBtn.setOnClickListener(v -> tapOnce());

        LinearLayout actions = Ui.row(this);
        Ui.pad(actions, this, 18, 2, 18, 0);
        actions.addView(pillButton(R.drawable.i3_plus, "إضافة ذكر", v -> addDhikr()));
        actions.addView(targetButton());
        actions.addView(pillButton(R.drawable.i3_refresh, "إعادة التصفير", v -> confirmReset()));
        page.addView(actions);

        goals = Ui.row(this);
        goals.setGravity(Gravity.CENTER);
        Ui.pad(goals, this, 18, 4, 18, 0);
        page.addView(goals);

        LinearLayout prog = Ui.row(this);
        prog.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(prog, this, 18, 4, 18, 0);
        percentView = Ui.text(this, "٠٪", 15, R.color.num_ink, true);
        percentView.setGravity(Gravity.CENTER);
        percentView.setBackground(Ui.goldFrame(this, R.color.surface, 14));
        Ui.pad(percentView, this, 10, 5, 10, 5);
        prog.addView(percentView, new LinearLayout.LayoutParams(
                Ui.dp(this, 62), ViewGroup.LayoutParams.WRAP_CONTENT));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(0, Ui.dp(this, 12), 1f);
        brp.setMarginStart(Ui.dp(this, 10));
        prog.addView(progress, brp);
        page.addView(prog);

        boolean tight = com.elaraby.hadith.ui.ThemeManager.fontScale(this) > 1.15f;
        LinearLayout recordHead = tight ? Ui.column(this) : Ui.row(this);
        recordHead.setGravity(Gravity.CENTER);
        Ui.pad(recordHead, this, 18, 4, 18, 2);
        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackground(Ui.round(this, R.color.brand, 18));
        Ui.pad(head, this, 16, 7, 16, 7);
        TextView headText = Ui.text(this, "سجل التسبيحات", 14, R.color.on_brand, true);
        headText.setGravity(Gravity.CENTER);
        headText.setSingleLine(!tight);
        headText.setMaxLines(tight ? 2 : 1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            headText.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        android.graphics.drawable.Drawable chart = getResources().getDrawable(R.drawable.i3_trending, null);
        chart.setBounds(0, 0, Ui.dp(this, 18), Ui.dp(this, 18));
        headText.setCompoundDrawablesRelative(chart, null, null, null);
        headText.setCompoundDrawablePadding(Ui.dp(this, 8));
        head.addView(headText);
        recordHead.addView(head, tight
                ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT)
                : new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.setOnClickListener(v -> showRecord());

        LinearLayout headB = Ui.row(this);
        headB.setGravity(Gravity.CENTER_VERTICAL);
        headB.setBackground(Ui.round(this, R.color.brand, 18));
        Ui.pad(headB, this, 16, 7, 16, 7);
        TextView headBText = Ui.text(this, "الفقاعة العائمة", 14, R.color.on_brand, true);
        headBText.setGravity(Gravity.CENTER);
        headBText.setSingleLine(!tight);
        headBText.setMaxLines(tight ? 2 : 1);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            headBText.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        android.graphics.drawable.Drawable bub = getResources().getDrawable(R.drawable.i3_misbaha, null);
        bub.setBounds(0, 0, Ui.dp(this, 18), Ui.dp(this, 18));
        headBText.setCompoundDrawablesRelative(bub, null, null, null);
        headBText.setCompoundDrawablePadding(Ui.dp(this, 8));
        headB.addView(headBText);
        headB.setOnClickListener(v -> toggleBubble());
        LinearLayout.LayoutParams hb = tight
                ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT)
                : new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (tight) { hb.topMargin = Ui.dp(this, 6); } else { hb.setMarginStart(Ui.dp(this, 8)); }
        recordHead.addView(headB, hb);
        page.addView(recordHead);

        TextView home = Ui.text(this, "العودة إلى الصفحة الرئيسية", 15, R.color.on_brand, true);
        home.setGravity(Gravity.CENTER);
        home.setSingleLine(true);
        home.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            home.setAutoSizeTextTypeUniformWithConfiguration(11, 15, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        home.setBackground(Ui.round(this, R.color.brand, 26));
        Ui.pad(home, this, 18, 10, 18, 10);
        home.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.setMarginStart(Ui.dp(this, 18));
        hlp.setMarginEnd(Ui.dp(this, 18));
        hlp.topMargin = Ui.dp(this, 6);
        hlp.bottomMargin = Ui.dp(this, 8);
        page.addView(home, hlp);
        return root;
    }

    private void toggleBubble() {
        if (com.elaraby.hadith.tasbih.BubbleService.running) {
            stopService(new android.content.Intent(this, com.elaraby.hadith.tasbih.BubbleService.class));
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.bubble_permission)
                    .setPositiveButton("الإعدادات", (d, w) -> startActivity(new android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        }
        com.elaraby.hadith.tasbih.BubbleService.start(this);
    }

    private AlertDialog recordDialog;

    /** The log, opened from its button: same three things the inline panel showed. */
    private void showRecord() {
        LinearLayout panel = Ui.row(this);
        panel.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(panel, this, 14, 16, 14, 16);

        LinearLayout last = Ui.column(this);
        last.setGravity(Gravity.CENTER);
        TextView lastNow = Ui.text(this, lastValue(), 13, R.color.text_primary, true);
        lastNow.setGravity(Gravity.CENTER);
        last.addView(lastNow);
        last.addView(Ui.text(this, "آخر تسبيح", 11, R.color.text_muted, false));
        panel.addView(last, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout total = Ui.column(this);
        total.setGravity(Gravity.CENTER);
        TextView totalNow = Ui.text(this, ar(store.total()), 22, R.color.brand, true);
        totalNow.setTypeface(android.graphics.Typeface.create(Ui.naskh(this), android.graphics.Typeface.BOLD));
        totalNow.setGravity(Gravity.CENTER);
        total.addView(totalNow);
        total.addView(Ui.text(this, "إجمالي التسبيحات", 11, R.color.text_muted, false));
        panel.addView(total, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout clear = Ui.column(this);
        clear.setGravity(Gravity.CENTER);
        clear.addView(Ui.icon(this, R.drawable.i3_trash, 30));
        clear.addView(Ui.text(this, "مسح السجل", 11, R.color.text_muted, false));
        clear.setOnClickListener(v -> confirmClear());
        panel.addView(clear, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        recordDialog = new AlertDialog.Builder(this).setView(panel)
                .setNegativeButton("إغلاق", null).show();
    }

    private String lastValue() {
        long at = store.lastSessionAt();
        if (at <= 0) return "—";
        long mins = Math.max(1, (System.currentTimeMillis() - at) / 60000);
        return mins < 60 ? "منذ " + ar((int) mins) + " دقيقة" : "منذ " + ar((int) (mins / 60)) + " ساعة";
    }

    private View pillButton(int icon, String label, View.OnClickListener click) {
        LinearLayout b = Ui.column(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.goldFrame(this, R.color.surface, 18));
        Ui.pad(b, this, 6, 5, 6, 5);
        b.addView(Ui.icon(this, icon, 24));
        boolean tight = com.elaraby.hadith.ui.ThemeManager.fontScale(this) > 1.15f;
        TextView t = Ui.text(this, label, tight ? 10f : 11.5f, R.color.text_primary, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            t.setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        Ui.margin(t, this, 0, 4, 0, 0);
        LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        b.addView(t, tlp2);
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(this, 5));
        lp.setMarginEnd(Ui.dp(this, 5));
        b.setLayoutParams(lp);
        return b;
    }

    private void tapOnce() {
        int c = store.tap();
        // A missing VIBRATE permission throws here on a real device and would take the whole
        // page down mid-tap, so every haptic is best-effort and can never break the count.
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (store.vibrate() && v != null) {
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    v.vibrate(18);
                }
            }
            if (c >= store.target() && store.goalAlert() && !store.goalShown()) {
                store.setGoalShown(true);
                if (v != null) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        v.vibrate(VibrationEffect.createWaveform(new long[]{0, 90, 90, 90, 90, 240}, -1));
                    } else {
                        v.vibrate(new long[]{0, 90, 90, 90, 90, 240}, -1);
                    }
                }
                com.elaraby.hadith.notify.Notifier.tasbihGoal(this, store.target());
            }
        } catch (Throwable ignored) {
        }
        refresh();
    }

    private void refresh() {
        int c = store.count();
        int t = store.target();
        dhikrText.setText(currentDhikr().text);
        // The count, «من X» and the completion pill are drawn by the ring itself; there are no
        // separate views for them, so nothing can disagree with what the beads show.
        if (c >= t && !store.goalShown()) store.setGoalShown(true);
        int pct = t <= 0 ? 0 : Math.min(100, Math.round(c * 100f / t));
        progress.setProgress(pct);
        percentView.setText(ar(pct) + "٪");
        ring.setState(33, c, t, ar(c), "من " + ar(t));

        buildGoals();
    }

    private Dhikr currentDhikr() {
        int i = Math.max(0, Math.min(adhkar.size() - 1, store.dhikrIndex()));
        return adhkar.get(i);
    }

    private void buildGoals() {
        goals.removeAllViews();
        int active = store.target();
        int[] values = {33, 100, 1000};
        for (int v : values) {
            boolean on = v == active;
            LinearLayout chip = Ui.row(this);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(on ? Ui.goldFrame(this, R.color.gold_soft, 18)
                    : (isNight() ? Ui.stroked(this, R.color.surface, 18, R.color.gold_edge, 1)
                    : Ui.round(this, R.color.brand, 18)));
            Ui.pad(chip, this, 6, 7, 6, 7);
            if (on) {
                TextView check = Ui.text(this, "✓", 14, R.color.brand_deep, true);
                check.setGravity(Gravity.CENTER);
                chip.addView(check);
                Ui.margin(check, this, 5, 0, 5, 0);
            }
            TextView num = Ui.text(this, ar(v), 16,
                    on ? R.color.brand_deep : R.color.on_brand, true);
            if (!on && isNight()) num.setTextColor(Ui.color(this, R.color.num_ink));
            num.setGravity(Gravity.CENTER);
            chip.addView(num);
            chip.setOnClickListener(x -> {
                store.setTarget(v);
                refresh();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginStart(Ui.dp(this, 5));
            lp.setMarginEnd(Ui.dp(this, 5));
            goals.addView(chip, lp);
        }
    }

    private void pickDhikr() {
        startActivity(new android.content.Intent(this, DhikrPickerActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store == null) return;
        adhkar = Dhikr.all(store.customJson());
        refresh();
    }

    private void addDhikr() {
        EditText in = new EditText(this);
        in.setHint("اكتب الذكر");
        in.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("إضافة ذكر")
                .setView(in)
                .setPositiveButton("إضافة", (d, w) -> {
                    String t = in.getText().toString().trim();
                    if (t.isEmpty()) return;
                    store.setCustomJson(Dhikr.addCustom(store.customJson(), t));
                    adhkar = Dhikr.all(store.customJson());
                    store.setDhikrIndex(adhkar.size() - 1);
                    refresh();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void askTarget() {
        EditText in = new EditText(this);
        in.setHint("الهدف");
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        // his screen carries no Latin digits, not even in an input box: the field shows the
        // number in Arabic-Indic and the typed value is converted back before it is read
        in.setText(ar(store.target()));
        new AlertDialog.Builder(this)
                .setTitle("تحديد هدف")
                .setView(in)
                .setPositiveButton("حفظ", (d, w) -> {
                    int v = parseNumber(in.getText().toString());
                    if (v > 0) store.setTarget(v);
                    refresh();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("إعادة التصفير")
                .setMessage("سيبدأ العد من الصفر، وتُحفظ الجلسة الحالية في السجل.")
                .setPositiveButton("تصفير", (d, w) -> {
                    store.reset();
                    refresh();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("مسح السجل")
                .setMessage("سيُمسح السجل والإجمالي، ولا يمكن التراجع.")
                .setPositiveButton("مسح", (d, w) -> {
                    store.clearSessions();
                    refresh();
                    // the panel on screen was built from the old numbers: rebuild it
                    if (recordDialog != null) {
                        recordDialog.dismiss();
                        recordDialog = null;
                        showRecord();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSettings() {
        final String[] items = {"اهتزاز عند الضغط", "تنبيه اكتمال الهدف"};
        final boolean[] on = {store.vibrate(), store.goalAlert()};
        new AlertDialog.Builder(this)
                .setTitle("إعدادات السبحة")
                .setMultiChoiceItems(items, on, (d, which, checked) -> {
                    on[which] = checked;
                    if (which == 0) store.setVibrate(checked);
                    if (which == 1) store.setGoalAlert(checked);
                })
                .setPositiveButton("تم", null)
                .show();
    }

    private boolean isNight() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Reads a target typed in either digit set, so an Arabic-Indic keyboard and a Latin one both work. */
    static int parseNumber(String s) {
        if (s == null) return 0;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '٠' && ch <= '٩') b.append((char) ('0' + (ch - '٠')));
            else if (ch >= '۰' && ch <= '۹') b.append((char) ('0' + (ch - '۰')));
            else if (ch >= '0' && ch <= '9') b.append(ch);
        }
        if (b.length() == 0) return 0;
        try {
            return Math.min(100000, Integer.parseInt(b.toString()));
        } catch (Exception e) {
            return 0;
        }
    }

    /** His screen carries no Latin digits. */
    static String ar(int n) {
        char[] d = "٠١٢٣٤٥٦٧٨٩".toCharArray();
        String s = String.valueOf(Math.abs(n));
        StringBuilder b = new StringBuilder(n < 0 ? "\u061C-" : "");
        for (int i = 0; i < s.length(); i++) b.append(d[s.charAt(i) - '0']);
        return b.toString();
    }

    /** The tap disc: deep purple face inside a thick gold rim. */
    private android.graphics.drawable.Drawable goldTapButton() {
        android.graphics.drawable.GradientDrawable face = new android.graphics.drawable.GradientDrawable();
        face.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        face.setColor(0xFF3B1E63);
        face.setStroke(Ui.dp(this, 5), isNight() ? Ui.color(this, R.color.gold) : 0xFFE3B93F);
        android.graphics.drawable.GradientDrawable inner = new android.graphics.drawable.GradientDrawable();
        inner.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        inner.setColor(0x00000000);
        inner.setStroke(Math.max(1, Ui.dp(this, 1)), Ui.color(this, R.color.gold_edge));
        android.graphics.drawable.LayerDrawable layers =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{face, inner});
        layers.setLayerInset(1, Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        return layers;
    }

    private View targetButton() {
        LinearLayout b = Ui.column(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.goldFrame(this, R.color.surface, 18));
        Ui.pad(b, this, 6, 10, 6, 10);
        b.addView(Glyph.bullseye(this, Ui.color(this, R.color.gold),
                        Ui.color(this, R.color.brand)),
                new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));
        boolean tight2 = com.elaraby.hadith.ui.ThemeManager.fontScale(this) > 1.15f;
        TextView t = Ui.text(this, "تحديد هدف", tight2 ? 10f : 11.5f, R.color.text_primary, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            t.setAutoSizeTextTypeUniformWithConfiguration(7, 12, 1,
                    android.widget.TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM);
        }
        Ui.margin(t, this, 0, 4, 0, 0);
        b.addView(t, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        b.setOnClickListener(v -> askTarget());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(this, 5));
        lp.setMarginEnd(Ui.dp(this, 5));
        b.setLayoutParams(lp);
        return b;
    }

    private View gearSlot(View back) {
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        return back;
    }
}
