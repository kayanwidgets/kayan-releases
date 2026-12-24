package com.elaraby.hadith;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.daily.DailyPicker;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.Ui;

public class MainActivity extends BaseActivity {

    private HadithRepository repo;
    private LinearLayout updateStrip;
    private TextView updateStripText;
    private TextView updateStripButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            repo = HadithRepository.get(this);
        } catch (Exception e) {
            repo = null;
        }
        setScreen(build(), true);
        boolean cityAsked = askCityOnce();
        if (!cityAsked) askNotificationsOnce();
        askExactAlarmsOnce();
        askHeadsUpOnce();
        // once a day at most, off the main thread, and silent unless there is a newer build:
        // a newer one gets a strip at the top of this screen, one tap from installing
        com.elaraby.hadith.net.Updater.autoCheck(this, this::showUpdateStrip);
        // the same once-a-day check for the text itself: silent, downloaded in the background,
        // applied on the next launch. A text correction must never need a new APK again.
        com.elaraby.hadith.data.ContentPack.autoCheck(getApplicationContext());
    }

    /**
     * One question on the first launch, and only one: which city's prayer times? A man in
     * Riyadh must not be handed Cairo's times without being told. Skipping is allowed and
     * leaves the card saying القاهرة plainly, which is the city the times are computed for.
     */
    private boolean askCityOnce() {
        final android.content.SharedPreferences p =
                getSharedPreferences("settings", MODE_PRIVATE);
        if (p.getBoolean("city_asked", false)) return false;
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.city_ask_title))
                .setMessage(getString(R.string.city_ask_body))
                .setPositiveButton(getString(R.string.city_ask_pick), (d, w) -> {
                    p.edit().putBoolean("city_asked", true).apply();
                    android.content.Intent i = new android.content.Intent(this, SettingsActivity.class);
                    i.putExtra(SettingsActivity.EXTRA_PICK_CITY, true);
                    startActivity(i);
                })
                .setNeutralButton(getString(R.string.city_ask_here), (d, w) -> {
                    p.edit().putBoolean("city_asked", true).apply();
                    android.content.Intent i = new android.content.Intent(this, SettingsActivity.class);
                    i.putExtra(SettingsActivity.EXTRA_USE_LOCATION, true);
                    startActivity(i);
                })
                .setNegativeButton(getString(R.string.city_ask_skip), (d, w) ->
                        p.edit().putBoolean("city_asked", true).apply())
                .setCancelable(true)
                .show();
        return true;
    }

    /**
     * A notification he never sees is not a notification. If the channel is no longer set to
     * pop a banner (the system or he himself turned it down), say so once and offer the row.
     */
    private void askHeadsUpOnce() {
        if (!com.elaraby.hadith.notify.Plan.master(this)) return;
        if (com.elaraby.hadith.notify.Notifier.headsUp(this)) return;
        android.content.SharedPreferences p = getSharedPreferences("settings", MODE_PRIVATE);
        if (p.getBoolean("headsup_asked", false)) return;
        p.edit().putBoolean("headsup_asked", true).apply();
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.headsup_title))
                .setMessage(getString(R.string.headsup_body))
                .setPositiveButton(getString(R.string.exact_alarm_open), (d, w) ->
                        com.elaraby.hadith.notify.Notifier.openChannelSettings(this))
                .setNegativeButton(getString(R.string.update_later), null)
                .show();
    }

    /**
     * Prayer notifications are worth nothing if Doze delivers them minutes late. On Android 12
     * and later the system needs an exact-alarm permission for that; it is asked once, and
     * only when the prayer notifications are actually on.
     */
    private void askExactAlarmsOnce() {
        if (com.elaraby.hadith.notify.Scheduler.exactAllowed(this)) return;
        if (!com.elaraby.hadith.notify.Plan.master(this)) return;
        android.content.SharedPreferences p = getSharedPreferences("settings", MODE_PRIVATE);
        if (p.getBoolean("exact_asked", false)) return;
        p.edit().putBoolean("exact_asked", true).apply();
        new android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.exact_alarm_title))
                .setMessage(getString(R.string.exact_alarm_body))
                .setPositiveButton(getString(R.string.exact_alarm_open), (d, w) ->
                        com.elaraby.hadith.notify.Scheduler.askExactPermission(this))
                .setNegativeButton(getString(R.string.update_later), null)
                .show();
    }

    /**
     * Android 13 and later refuse every notification until the app asks, and a fresh install
     * that only asks from inside Settings is an install that never notifies. One request, on
     * first launch, after the city question has had its turn.
     */
    private void askNotificationsOnce() {
        if (android.os.Build.VERSION.SDK_INT < 33) return;
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        android.content.SharedPreferences p = getSharedPreferences("settings", MODE_PRIVATE);
        if (p.getBoolean("notif_asked", false)) return;
        p.edit().putBoolean("notif_asked", true).apply();
        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 90);
    }

    @Override
    protected int tabIndex() {
        return TAB_HOME;
    }

    /**
     * One strip, one button, at the top of the home screen. Tapping it downloads the APK
     * inside this app and opens the system installer; Android still asks for its own single
     * confirmation, which no app can skip. Silent unless there is a newer version.
     */
    private View updateStripView() {
        updateStrip = Ui.row(this);
        updateStrip.setGravity(Gravity.CENTER_VERTICAL);
        updateStrip.setBackground(Ui.stroked(this, R.color.surface_alt, 16, R.color.gold_edge, 1));
        Ui.pad(updateStrip, this, 12, 10, 12, 10);

        updateStripText = Ui.text(this, "", 13, R.color.text_primary, true);
        updateStripText.setGravity(Gravity.CENTER_VERTICAL);
        updateStrip.addView(updateStripText,
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        updateStripButton = Ui.text(this, getString(R.string.update_strip_btn), 13,
                R.color.on_brand, true);
        updateStripButton.setGravity(Gravity.CENTER);
        updateStripButton.setBackground(Ui.round(this, R.color.brand, 14));
        updateStripButton.setPadding(Ui.dp(this, 18), Ui.dp(this, 8),
                Ui.dp(this, 18), Ui.dp(this, 8));
        LinearLayout.LayoutParams blp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMarginStart(Ui.dp(this, 10));
        updateStrip.addView(updateStripButton, blp);

        LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(this, 14);
        slp.rightMargin = Ui.dp(this, 14);
        slp.topMargin = Ui.dp(this, 8);
        updateStrip.setLayoutParams(slp);
        updateStrip.setVisibility(View.GONE);
        return updateStrip;
    }

    /** public so the render test can show the strip without a network */
    public void showUpdateStrip(final com.elaraby.hadith.net.Updater.Info info) {
        if (updateStrip == null || info == null) return;
        updateStripText.setText(getString(R.string.update_strip, info.versionName));
        updateStrip.setVisibility(View.VISIBLE);
        updateStripButton.setOnClickListener(v -> startUpdate(info));
    }

    private void startUpdate(final com.elaraby.hadith.net.Updater.Info info) {
        updateStripText.setText(getString(R.string.update_strip_downloading, 0));
        updateStripButton.setEnabled(false);
        com.elaraby.hadith.net.Updater.fetchAndInstall(this, info,
                new com.elaraby.hadith.net.Updater.InstallProgress() {
                    @Override public void onPercent(int percent) {
                        if (updateStripText == null) return;
                        if (percent == com.elaraby.hadith.net.Updater.PROGRESS_RETRY) {
                            updateStripText.setText(getString(R.string.update_reconnecting));
                        } else if (percent >= 0) {
                            updateStripText.setText(
                                    getString(R.string.update_strip_downloading, percent));
                        }
                    }

                    @Override public void onFailed(String message) {
                        if (updateStripText == null) return;
                        updateStripText.setText(getString(R.string.update_strip_failed));
                        updateStripButton.setEnabled(true);
                    }
                });
    }

    private View build() {
        ScrollView scroll = Ui.scroll(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.color(this, R.color.bg));

        LinearLayout page = Ui.column(this);
        // the artwork is full-bleed to the very top, under the status bar
        page.setPadding(0, 0, 0, 0);
        // the update strip sits above everything, and is invisible until there is something to say
        page.addView(updateStripView());
        page.addView(header());
        page.addView(body());
        scroll.addView(page);
        return scroll;
    }

    private View header() {
        LinearLayout h = Ui.column(this);
        h.setBackgroundColor(Ui.color(this, R.color.bg));

        // The illustration runs full width and bleeds into the page colour at
        // its foot, so there is no seam between the art and the ivory below.
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.header_real);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        // the artwork is 1920x1000 with its own fade to transparent at the foot:
        // keep the aspect, fill the width, no scrim and no overlay on top of it
        int screenW = getResources().getDisplayMetrics().widthPixels;
        h.addView(art, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenW * 1000f / 1920f)));

        // Two views, not one two-line view: Aref Ruqaa's leading is tight enough
        // that a multi-line TextView overlaps its own lines.
        // the name sits on one line now: «هدي النبي ﷺ» is short enough to breathe,
        // and it shrinks its own type on a narrow screen instead of wrapping
        // «هدي النبي» and the ﷺ mark are two views: in the title face the ﷺ ligature came from a
        // fallback font whose advance was short, so it drew on top of the last letter of «النبي»
        String full = getString(R.string.app_name);
        int cut = full.lastIndexOf(' ');
        String head = cut > 0 ? full.substring(0, cut) : full;
        String mark = cut > 0 ? full.substring(cut + 1) : "";
        LinearLayout titleRow = Ui.row(this);
        titleRow.setGravity(Gravity.CENTER);
        TextView name = Ui.text(this, head, 32, R.color.header_title, true);
        name.setTypeface(Ui.title(this));
        name.setGravity(Gravity.CENTER);
        name.setIncludeFontPadding(false);
        name.setMaxLines(1);
        name.setAutoSizeTextTypeUniformWithConfiguration(20, 32, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        titleRow.addView(name, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        if (!mark.isEmpty()) {
            TextView salla = Ui.text(this, mark, 24, R.color.header_title, true);
            salla.setTypeface(Ui.title(this));
            salla.setIncludeFontPadding(false);
            salla.setMaxLines(1);
            // the ﷺ ligature comes from a fallback font whose ink runs past its advance, so the
            // mark keeps a real gap from the last letter instead of sitting on it
            // the gap has to be on the side that faces the name: in RTL the mark sits to the
            // left of it, so the margin goes on the right edge, not the left
            Ui.margin(salla, this, 0, 0, 18, 0);
            titleRow.addView(salla, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams nlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 2);
        h.addView(titleRow, nlp);

        TextView tagline = Ui.text(this, getString(R.string.app_tagline), 13,
                R.color.header_sub, false);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams gp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        gp.topMargin = Ui.dp(this, 6);
        h.addView(tagline, gp);

        View divider = new View(this);
        divider.setBackgroundResource(R.drawable.art_divider);
        LinearLayout.LayoutParams dp = Ui.lp(Ui.dp(this, 150), Ui.dp(this, 12));
        dp.gravity = Gravity.CENTER_HORIZONTAL;
        dp.topMargin = Ui.dp(this, 8);
        h.addView(divider, dp);

        LinearLayout search = Ui.row(this);
        search.setBackground(Ui.round(this, R.color.surface, 26));
        search.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        search.setElevation(Ui.dp(this, 3));
        TextView hint = Ui.text(this, getString(R.string.search_hint), 15, R.color.text_muted, false);
        search.addView(hint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView glass = Ui.icon(this, R.drawable.ic_search, 22);
        glass.setColorFilter(Ui.color(this, R.color.gold));
        Ui.margin(glass, this, 12, 0, 0, 0);
        search.addView(glass);
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 54));
        sp.topMargin = Ui.dp(this, 16);
        sp.leftMargin = Ui.dp(this, 18);
        sp.rightMargin = Ui.dp(this, 18);
        h.addView(search, sp);
        search.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        return h;
    }

    private View body() {
        LinearLayout b = Ui.column(this);
        Ui.pad(b, this, 18, 16, 18, 120);

        if (repo == null || !repo.hasData()) {
            b.addView(noDataCard());
            return b;
        }

        try {
            Hadith daily = DailyPicker.today(this);
            if (daily != null) {
                String meta = Cards.sourceName(this, daily.coll)
                        + (daily.citation().isEmpty() ? "" : " · " + getString(R.string.number) + " " + com.elaraby.hadith.prayer.PrayerTimes.digits(daily.citation()));
                b.addView(Cards.daily(this, getString(R.string.hadith_of_day),
                        Cards.excerpt(daily.text, 220), meta, v -> openHadith(daily.id)));
                Ui.spacer(this, 18);
            }
        } catch (Exception ignored) {
        }

        // ورد اليوم: one card, same shape as the tasbih row, and it says where he stands
        b.addView(wirdCard());
        Ui.spacer(this, 18);

        b.addView(Ui.section(this, "المكتبة"));
        Ui.spacer(this, 10);

        // Two tiles only: حديث اليوم lives in the card above, المفضلة in the bottom
        // bar. Each tile carries a real count of what is inside it.
        LinearLayout row1 = Ui.row(this);
        row1.addView(Cards.tile(this, R.drawable.i3_quran_book, getString(R.string.bukhari),
                        com.elaraby.hadith.tasbih.Digits.ar(repo.countIn(HadithRepository.BUKHARI)) + " حديث",
                        v -> openBooks(HadithRepository.BUKHARI)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View gap1 = new View(this);
        row1.addView(gap1, new LinearLayout.LayoutParams(Ui.dp(this, 12), 1));
        row1.addView(Cards.tile(this, R.drawable.i3_quill, getString(R.string.muslim),
                        com.elaraby.hadith.tasbih.Digits.ar(repo.countIn(HadithRepository.MUSLIM)) + " حديث",
                        v -> openBooks(HadithRepository.MUSLIM)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        b.addView(row1);
        Ui.spacer(this, 10);

        // المواضيع: a small card of its own, right under the library tiles
        LinearLayout topics = Ui.row(this);
        topics.setGravity(Gravity.CENTER_VERTICAL);
        topics.setBackground(Ui.goldFrame(this, R.color.surface, 18));
        Ui.pad(topics, this, 14, 10, 14, 10);
        topics.addView(Ui.icon(this, R.drawable.i3_scroll, 36));
        LinearLayout tcol2 = Ui.column(this);
        LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp2.setMarginStart(Ui.dp(this, 10));
        topics.addView(tcol2, tlp2);
        tcol2.addView(Ui.text(this, getString(R.string.topics), 14.5f, R.color.brand, true));
        tcol2.addView(Ui.text(this, "تصفح بالأبواب اللي عنوانها فيه", 11.5f, R.color.text_muted, false));
        topics.setOnClickListener(v -> startActivity(new Intent(this, TopicsActivity.class)));
        b.addView(topics);
        Ui.spacer(this, 12);

        // الأذكار: حصن المسلم, one tap from home, with its real counts
        com.elaraby.hadith.data.Adhkar.load(this);
        LinearLayout adhkar = Ui.row(this);
        adhkar.setGravity(Gravity.CENTER_VERTICAL);
        adhkar.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(adhkar, this, 16, 12, 16, 12);
        adhkar.addView(Ui.icon(this, R.drawable.i3_mosque, 44));
        LinearLayout acol = Ui.column(this);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        alp.setMarginStart(Ui.dp(this, 12));
        adhkar.addView(acol, alp);
        acol.addView(Ui.text(this, "الأذكار", 15, R.color.brand, true));
        acol.addView(Ui.text(this, com.elaraby.hadith.data.ArabicText.adhkar(
                com.elaraby.hadith.data.Adhkar.dhikrCount()) + " في "
                + com.elaraby.hadith.data.ArabicText.babs(com.elaraby.hadith.data.Adhkar.chapterCount()),
                11.5f, R.color.text_muted, false));
        adhkar.setOnClickListener(v -> startActivity(new Intent(this, AdhkarActivity.class)));
        b.addView(adhkar);
        Ui.spacer(this, 12);

        // the tasbih lives one tap from home
        LinearLayout tasbih = Ui.row(this);
        tasbih.setGravity(Gravity.CENTER_VERTICAL);
        tasbih.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(tasbih, this, 16, 12, 16, 12);
        tasbih.addView(Ui.icon(this, R.drawable.i3_misbaha, 44));
        LinearLayout tcol = Ui.column(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 12));
        tasbih.addView(tcol, tlp);
        tcol.addView(Ui.text(this, "السبحة الإلكترونية", 15, R.color.brand, true));
        tcol.addView(Ui.text(this, "سبحة عادية وعائمة", 11.5f, R.color.text_muted, false));
        tasbih.setOnClickListener(v -> startActivity(new Intent(this, TasbihActivity.class)));
        b.addView(tasbih);

        b.addView(savedSection());
        return b;
    }

    /** The saved hadiths, at the foot of the home screen; empty on first run, never faked. */
    private View savedSection() {
        LinearLayout col = Ui.column(this);
        col.addView(Ui.section(this, getString(R.string.saved_section)));

        int favCount = repo.favouritesCount();
        java.util.List<HadithRepository.Hit> favs = repo.favourites(2);
        if (favCount == 0 || favs.isEmpty()) {
            LinearLayout card = Ui.column(this);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setBackground(Ui.goldFrame(this, R.color.surface, 18));
            Ui.pad(card, this, 18, 18, 18, 18);

            ImageView star = Ui.icon(this, R.drawable.i3_bookmark, 40);
            card.addView(star, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));

            TextView title = Ui.text(this, getString(R.string.saved_empty), 14.5f,
                    R.color.text_primary, true);
            title.setGravity(Gravity.CENTER);
            Ui.margin(title, this, 0, 10, 0, 0);
            card.addView(title);

            TextView hint = Ui.text(this, getString(R.string.saved_empty_hint), 12,
                    R.color.text_muted, false);
            hint.setGravity(Gravity.CENTER);
            hint.setLineSpacing(Ui.dp(this, 3), 1f);
            Ui.margin(hint, this, 0, 4, 0, 0);
            card.addView(hint);

            card.setOnClickListener(v -> startActivity(new Intent(this, FavouritesActivity.class)));
            col.addView(card);
            return col;
        }

        int shown = Math.min(2, favs.size());
        for (int i = 0; i < shown; i++) {
            final HadithRepository.Hit h = favs.get(i);
            View row = Cards.resultRow(this, h, false, v -> openHadith(h.id));
            if (i > 0) Ui.margin(row, this, 0, 8, 0, 0);
            col.addView(row);
        }
        TextView all = Ui.text(this, getString(R.string.saved_see_all, com.elaraby.hadith.tasbih.Digits.ar(favCount)), 12.5f,
                R.color.brand, true);
        all.setGravity(Gravity.CENTER);
        Ui.pad(all, this, 0, 10, 0, 2);
        all.setOnClickListener(v -> startActivity(new Intent(this, FavouritesActivity.class)));
        col.addView(all);
        return col;
    }

    private View wirdCard() {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(card, this, 16, 12, 16, 12);
        card.addView(Ui.icon(this, R.drawable.i3_calendar_clock, 44));

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(this, 12));
        card.addView(col, lp);

        String today = com.elaraby.hadith.daily.Wird.today();
        int read = com.elaraby.hadith.daily.Wird.readCount(this, today);
        int total = com.elaraby.hadith.daily.Wird.SIZE;
        String sub = read <= 0 ? getString(R.string.wird_card_new)
                : read >= total ? getString(R.string.wird_card_done)
                : getString(R.string.wird_card_part, com.elaraby.hadith.tasbih.Digits.ar(read));

        col.addView(Ui.text(this, getString(R.string.wird_title), 15, R.color.brand, true));
        col.addView(Ui.text(this, sub, 11.5f, R.color.text_muted, false));

        card.setOnClickListener(v -> startActivity(new Intent(this, WirdActivity.class)));
        return card;
    }

    private View noDataCard() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.stroked(this, R.color.surface, 18, R.color.divider, 1));
        Ui.pad(card, this, 18, 18, 18, 18);
        card.addView(Ui.section(this, getString(R.string.no_data)));
        Ui.spacer(this, 6);
        card.addView(Ui.caption(this, getString(R.string.no_data_hint)));
        return card;
    }

    private void openHadith(String id) {
        Intent i = new Intent(this, HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, id);
        startActivity(i);
    }

    private void openBooks(String coll) {
        Intent i = new Intent(this, BooksActivity.class);
        i.putExtra(BooksActivity.EXTRA_COLL, coll);
        startActivity(i);
    }
}
