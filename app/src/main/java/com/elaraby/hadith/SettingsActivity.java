package com.elaraby.hadith;

import android.Manifest;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.elaraby.hadith.daily.DailyScheduler;
import com.elaraby.hadith.notify.Plan;
import com.elaraby.hadith.notify.Scheduler;
import com.elaraby.hadith.prayer.Method;
import com.elaraby.hadith.prayer.PrayerTimes;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.ui.Ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class SettingsActivity extends BaseActivity {

    /** A first-run question sends the user here for one of these two. */
    public static final String EXTRA_PICK_CITY = "pick_city";
    public static final String EXTRA_USE_LOCATION = "use_location";

    private LinearLayout notifBody;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(build(), true);
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_PICK_CITY, false)) {
            pickPlace();
        } else if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_USE_LOCATION, false)) {
            useMyLocation();
        }
    }

    @Override
    protected int tabIndex() {
        return TAB_SETTINGS;
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, getString(R.string.settings), false));

        ScrollView scroll = Ui.scroll(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 24);

        body.addView(sectionLabel(getString(R.string.theme)));
        LinearLayout themeRow = Ui.row(this);
        themeRow.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        String current = ThemeManager.mode(this);
        String[] modes = {ThemeManager.LIGHT, ThemeManager.DARK, ThemeManager.AUTO};
        String[] labels = {getString(R.string.theme_light), getString(R.string.theme_dark),
                getString(R.string.theme_auto)};
        for (int i = 0; i < modes.length; i++) {
            final String mode = modes[i];
            TextView pill = Bars.pill(this, labels[i], mode.equals(current));
            pill.setOnClickListener(v -> {
                ThemeManager.setMode(this, mode);
                recreate();
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            themeRow.addView(pill, lp);
        }
        body.addView(themeRow);

        // the recitation speed: the file's voice at the reader's pace, pitch untouched
        body.addView(sectionLabel("سرعة صوت الأذكار"));
        LinearLayout speedRow = Ui.row(this);
        speedRow.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        float curSpeed = ThemeManager.speed(this);
        String[] speedLabels = {"1×", "1.25×", "1.5×", "2×", "2.5×"};
        for (int i = 0; i < ThemeManager.SPEEDS.length; i++) {
            final float sp = ThemeManager.SPEEDS[i];
            // five chips share the row at every width: at 320dp a wrap_content row overflowed
            // and the selected chip was clipped off the edge
            boolean on = Math.abs(sp - curSpeed) < 0.01f;
            TextView pill = Ui.text(this, speedLabels[i], 12,
                    on ? R.color.chip_selected_text : R.color.text_secondary, on);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(Ui.dp(this, 6), Ui.dp(this, 9), Ui.dp(this, 6), Ui.dp(this, 9));
            pill.setBackground(on ? Ui.round(this, R.color.chip_selected, 20)
                    : Ui.round(this, R.color.chip_bg, 20));
            pill.setOnClickListener(v -> {
                ThemeManager.setSpeed(this, sp);
                recreate();
            });
            LinearLayout.LayoutParams lp = Ui.lpWeight(1f);
            lp.setMarginEnd(Ui.dp(this, i == ThemeManager.SPEEDS.length - 1 ? 0 : 6));
            speedRow.addView(pill, lp);
        }
        body.addView(speedRow);

        adhkarAutoSection(body);

        notificationsSection(body);

        body.addView(sectionLabel(getString(R.string.favourites)));
        LinearLayout favCard = card();
        favCard.addView(settingRow(getString(R.string.manage_favourites), null,
                v -> startActivity(new Intent(this, FavouritesActivity.class))));
        body.addView(favCard);

        body.addView(sectionLabel(getString(R.string.about)));
        LinearLayout aboutCard = card();
        aboutCard.addView(settingRow(getString(R.string.share_app), null, v -> shareApp()));
        aboutCard.addView(Ui.divider(this));
        // «تقييم التطبيق» stays out until the app is on a store: there is no link to open yet
        aboutCard.addView(settingRow(getString(R.string.privacy), null, v -> showPrivacy()));
        aboutCard.addView(settingRow(getString(R.string.sources), null,
                v -> startActivity(new android.content.Intent(this, SourcesActivity.class))));
        aboutCard.addView(Ui.divider(this));
        aboutCard.addView(settingRow(getString(R.string.about), versionName(), v -> showAbout()));
        if (com.elaraby.hadith.net.Updater.enabled()) {
            aboutCard.addView(Ui.divider(this));
            aboutCard.addView(settingRow(getString(R.string.update_title), versionWithCode(),
                    v -> checkUpdate()));
        }
        body.addView(aboutCard);

        TextView foot = Ui.caption(this, getString(R.string.app_name) + " · " + getString(R.string.app_tagline));
        foot.setGravity(Gravity.CENTER);
        Ui.margin(foot, this, 0, 22, 0, 0);
        body.addView(foot);

        scroll.addView(body);
        page.addView(scroll);
        return page;
    }

    /**
     * «الأذكار في وقتها»: a time for the morning list and a time for the evening list, each with
     * its own switch, and the plain lines about what the phone will and will not do.
     */
    private void adhkarAutoSection(LinearLayout body) {
        body.addView(sectionLabel("الأذكار في وقتها"));

        LinearLayout box = card();
        box.addView(autoRow(com.elaraby.hadith.daily.AdhkarAuto.MORNING, "أذكار الصباح"));
        box.addView(Ui.divider(this));
        box.addView(autoRow(com.elaraby.hadith.daily.AdhkarAuto.EVENING, "أذكار المساء"));
        body.addView(box);

        LinearLayout notes = card();
        notes.addView(note("إن لم تفتح التطبيق خلال "
                + com.elaraby.hadith.tasbih.Digits.ar(com.elaraby.hadith.daily.AdhkarAuto.GRACE_MINUTES)
                + " دقائق من الموعد، يبدأ التشغيل تلقائيًا من أول ذكر، وكل ذكر بتسجيله، ويعمل والتطبيق مغلق والشاشة مقفولة."));
        notes.addView(Ui.divider(this));
        notes.addView(note("لو رفضت إذن الإشعارات، التشغيل يبدأ في وقته، لكن لن يظهر تنبيه على الشاشة ولا زر إيقاف في شريط الإشعارات."));
        notes.addView(Ui.divider(this));
        notes.addView(note("على سامسونج وشاومي وأوبو وفيفو قد يوقف النظام التشغيل إذا بقيت الشاشة مقفولة طويلًا. من إعدادات البطارية للتطبيق اختر «بلا قيود»."));
        Ui.margin(notes, this, 0, 8, 0, 0);
        body.addView(notes);
    }

    private View note(String text) {
        TextView t = Ui.text(this, text, 12, R.color.text_secondary, false);
        t.setTypeface(Ui.naskh(this));
        Ui.pad(t, this, 14, 10, 14, 10);
        return t;
    }

    private View autoRow(String which, String title) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(row, this, 14, 8, 14, 8);
        TextView name = Ui.text(this, title, 14.5f, R.color.text_primary, false);
        name.setSingleLine(true);
        name.setAutoSizeTextTypeUniformWithConfiguration(11, 14, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clock = Ui.text(this, com.elaraby.hadith.daily.AdhkarAuto.label(this, which),
                13, R.color.brand, true);
        clock.setOnClickListener(v -> pickAutoTime(which));
        // عند الخط العريض على ٣٦٠dp كان الوقت بيتزنق تحت المفتاح؛ سطر واحد ومساحة محفوظة
        clock.setSingleLine(true);
        clock.setMinWidth(Ui.dp(this, 62));
        clock.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(Ui.dp(this, 8));
        row.addView(clock, clp);

        Switch sw = new Switch(this);
        sw.setChecked(com.elaraby.hadith.daily.AdhkarAuto.on(this, which));
        sw.setOnCheckedChangeListener((b, on) -> {
            com.elaraby.hadith.daily.AdhkarAuto.setOn(this, which, on);
            if (on) askNotifForAuto();
            Toast.makeText(this, on
                    ? "سيبدأ في " + com.elaraby.hadith.daily.AdhkarAuto.label(this, which)
                    : "أُوقف", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMarginStart(Ui.dp(this, 12));
        row.addView(sw, slp);
        return row;
    }

    /**
     * منتقي الوقت بنظام ١٢ ساعة بـص/م ظاهرة. كان ٢٤ ساعة، فالمستخدم يختار «٨» وهو عايز ٨ مساءً
     * فيتخزن ٨ صباحًا والفترة تفضل «ص» — ده كان عيب «ص/م مش بتتقلب».
     * وبعد الاختيار الفترة بتتصلح حسب الصف: الصباح صباحًا والمساء مساءً.
     */
    private void pickAutoTime(String which) {
        int m = com.elaraby.hadith.daily.AdhkarAuto.minutes(this, which);
        boolean morning = com.elaraby.hadith.daily.AdhkarAuto.MORNING.equals(which);
        new TimePickerDialog(this, (view, h, min) -> {
            int picked = h * 60 + min;
            int fixed = com.elaraby.hadith.daily.AdhkarAuto.normalize(which, picked);
            com.elaraby.hadith.daily.AdhkarAuto.setMinutes(this, which, fixed);
            if (fixed != picked) {
                Toast.makeText(this, (morning ? "أذكار الصباح صباحًا" : "أذكار المساء مساءً")
                        + " — اتظبط على " + com.elaraby.hadith.daily.AdhkarAuto.label(this, which),
                        Toast.LENGTH_LONG).show();
            }
            recreate();
        }, m / 60, m % 60, false).show();
    }

    /** Android 13 and up asks once; a refusal is allowed and only costs the banner. */
    private void askNotifForAuto() {
        if (Build.VERSION.SDK_INT < 33) return;
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7310);
    }

    private LinearLayout card() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.stroked(this, R.color.surface, 18, R.color.divider, 1));
        c.setElevation(Ui.dp(this, 1));
        return c;
    }

    private TextView sectionLabel(String text) {
        TextView t = Ui.text(this, text, 12.5f, R.color.text_muted, true);
        Ui.margin(t, this, 4, 16, 0, 8);
        return t;
    }

    private View settingRow(String title, String value, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        Ui.pad(row, this, 14, 14, 14, 14);
        row.addView(Ui.text(this, title, 14, R.color.text_primary, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && !value.isEmpty()) {
            TextView v = Ui.text(this, value, 12.5f, R.color.text_muted, false);
            row.addView(v);
        }
        row.setOnClickListener(click);
        return row;
    }



    private void checkUpdate() {
        if (!com.elaraby.hadith.net.Updater.enabled()) return;
        Toast.makeText(this, R.string.update_checking, Toast.LENGTH_SHORT).show();
        com.elaraby.hadith.net.Updater.check(this, (info, error) -> {
            if (error != null || info == null) {
                Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show();
                return;
            }
            if (info.versionCode <= com.elaraby.hadith.net.Updater.currentVersionCode(this)) {
                Toast.makeText(this, R.string.update_latest, Toast.LENGTH_SHORT).show();
                return;
            }
            com.elaraby.hadith.net.Updater.promptAndInstall(this, info);
        });
    }

    /** The version as the screen shows it: Arabic-Indic digits, like every other number. */
    /** «0.7.0 (18)» in Arabic-Indic digits: what he is on, shown beside the check row. */
    private String versionWithCode() {
        try {
            android.content.pm.PackageInfo pi =
                    getPackageManager().getPackageInfo(getPackageName(), 0);
            String v = pi.versionName == null ? "" : pi.versionName;
            if (Build.VERSION.SDK_INT >= 28) {
                return PrayerTimes.digits(v) + " (" + PrayerTimes.digits(String.valueOf(pi.getLongVersionCode())) + ")";
            }
            return PrayerTimes.digits(v) + " (" + PrayerTimes.digits(String.valueOf(pi.versionCode)) + ")";
        } catch (Exception e) {
            return "";
        }
    }

    private String versionName() {
        try {
            return PrayerTimes.digits(getPackageManager().getPackageInfo(getPackageName(), 0).versionName);
        } catch (Exception e) {
            return "";
        }
    }

    private void shareApp() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, getString(R.string.app_name) + "\n"
                + getString(R.string.app_tagline));
        startActivity(Intent.createChooser(i, getString(R.string.share_app)));
    }


    private void showPrivacy() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.privacy)
                .setMessage(R.string.privacy_body)
                .setPositiveButton("حسنًا", null)
                .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.about)
                .setMessage(getString(R.string.app_name) + "\n"
                        + getString(R.string.version) + ": " + versionName() + "\n\n"
                        + getString(R.string.data_source) + ": صحيح البخاري وصحيح مسلم\n\n"
                        + getString(R.string.attribution))
                .setPositiveButton("حسنًا", null)
                .show();
    }
    // ------------------------------------------------------------------
    // Notifications: the five prayer alerts, the extra hadith reminders,
    // the calculation method and the place they are computed for.
    // ------------------------------------------------------------------

    private void notificationsSection(LinearLayout parent) {
        parent.addView(sectionLabel(getString(R.string.notifications)));
        notifBody = Ui.column(this);
        parent.addView(notifBody);
        rebuildNotifications();
    }

    private void rebuildNotifications() {
        if (notifBody == null) return;
        notifBody.removeAllViews();

        LinearLayout master = card();
        LinearLayout mrow = Ui.row(this);
        Ui.pad(mrow, this, 14, 6, 14, 6);
        mrow.addView(Ui.text(this, getString(R.string.notif_master), 14, R.color.text_primary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch msw = new Switch(this);
        msw.setChecked(Plan.master(this));
        msw.setOnCheckedChangeListener((b, on) -> {
            Plan.setMaster(this, on);
            Scheduler.rescheduleAll(this);
            if (on) askNotificationPermission();
            rebuildNotifications();
        });
        mrow.addView(msw);
        master.addView(mrow);
        LinearLayout hintRow = Ui.row(this);
        Ui.pad(hintRow, this, 14, 0, 14, 10);
        hintRow.addView(Ui.caption(this, getString(R.string.notif_master_hint)));
        master.addView(hintRow);
        notifBody.addView(master);

        if (!Plan.master(this)) return;

        // ---- prayer alerts
        TextView pt = sectionLabel(getString(R.string.prayer_times_section));
        Ui.margin(pt, this, 4, 18, 0, 4);
        notifBody.addView(pt);
        LinearLayout phint = Ui.row(this);
        Ui.pad(phint, this, 4, 0, 4, 8);
        phint.addView(Ui.caption(this, getString(R.string.prayer_section_hint)));
        notifBody.addView(phint);

        // which convention and which place produced the times below: never a time without
        // its method and its city, and both change when the user changes them
        LinearLayout methodLine = Ui.row(this);
        Ui.pad(methodLine, this, 4, 0, 4, 8);
        methodLine.addView(Ui.caption(this, Plan.method(this).label + " — " + Plan.cityName(this)));
        notifBody.addView(methodLine);

        // Android freezes exactness behind a user grant since 12: without it the alarm is
        // inexact and a reminder can arrive late, so say so and offer the one switch that fixes it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.app.AlarmManager amx =
                    (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (amx != null && !amx.canScheduleExactAlarms()) {
                LinearLayout ex = Ui.row(this);
                Ui.pad(ex, this, 14, 12, 14, 12);
                LinearLayout col = Ui.column(this);
                col.addView(Ui.text(this, getString(R.string.exact_alarm_title), 14.5f,
                        R.color.text_primary, false));
                Ui.spacer(this, 4);
                col.addView(Ui.caption(this, getString(R.string.exact_alarm_hint)));
                ex.addView(col, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                ex.setOnClickListener(v -> {
                    try {
                        startActivity(new Intent(
                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + getPackageName())));
                    } catch (Exception ignored) {
                    }
                });
                LinearLayout exc = card();
                exc.addView(ex);
                Ui.spacer(this, 10);
                notifBody.addView(exc);
            }
        }

        LinearLayout prayers = card();
        int[] times = Scheduler.today(this);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout row = Ui.row(this);
            Ui.pad(row, this, 14, 8, 14, 8);
            row.addView(Ui.text(this, PrayerTimes.NAMES[i], 14.5f, R.color.text_primary, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView clock = Ui.text(this, PrayerTimes.clock(times[i]), 13, R.color.brand, true);
            row.addView(clock);
            Switch sw = new Switch(this);
            sw.setChecked(Plan.prayerOn(this, i));
            sw.setOnCheckedChangeListener((b, on) -> {
                Plan.setPrayerOn(this, idx, on);
                Scheduler.schedule(this, Plan.KIND_PRAYER, idx);
                Scheduler.schedule(this, Plan.KIND_PRE, idx);
            });
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMarginStart(Ui.dp(this, 12));
            row.addView(sw, slp);
            prayers.addView(row);
            prayers.addView(Ui.divider(this));
        }

        LinearLayout pre = Ui.row(this);
        Ui.pad(pre, this, 14, 10, 14, 10);
        pre.addView(Ui.text(this, getString(R.string.pre_adhan), 14, R.color.text_primary, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int[] options = {0, 5, 10, 15};
        for (int m : options) {
            String label = m == 0 ? getString(R.string.pre_adhan_none) : PrayerTimes.digits(m);
            TextView pill = Bars.pill(this, label, Plan.preAdhan(this) == m);
            pill.setOnClickListener(v -> {
                Plan.setPreAdhan(this, m);
                Scheduler.rescheduleAll(this);
                rebuildNotifications();
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.dp(this, 6));
            pre.addView(pill, lp);
        }
        prayers.addView(pre);
        prayers.addView(Ui.divider(this));

        prayers.addView(settingRow(getString(R.string.calc_method), Plan.method(this).label,
                v -> pickMethod()));
        prayers.addView(Ui.divider(this));
        String place = Plan.useLocation(this) && Plan.hasFix(this)
                ? getString(R.string.my_location) : Plan.cityName(this);
        prayers.addView(settingRow(getString(R.string.place), place, v -> pickPlace()));
        notifBody.addView(prayers);

        // ---- extra hadith reminders
        TextView rt = sectionLabel(getString(R.string.reminders_section));
        Ui.margin(rt, this, 4, 18, 0, 4);
        notifBody.addView(rt);
        LinearLayout rhint = Ui.row(this);
        Ui.pad(rhint, this, 4, 0, 4, 8);
        rhint.addView(Ui.caption(this, getString(R.string.reminders_section_hint)));
        notifBody.addView(rhint);

        // one tap fires a real reminder through the same channel and code path the alarm uses,
        // so he can confirm on his own phone now instead of waiting for a prayer time
        LinearLayout testCol = Ui.column(this);
        Ui.pad(testCol, this, 4, 0, 4, 10);
        TextView testBtn = Bars.pill(this, getString(R.string.notif_test), true);
        testBtn.setOnClickListener(v -> {
            askNotificationPermission();
            com.elaraby.hadith.notify.Notifier.ensureChannel(this);
            com.elaraby.hadith.notify.Notifier.testNow(this);
            Toast.makeText(this, R.string.notif_test_toast, Toast.LENGTH_LONG).show();
        });
        LinearLayout testRow = Ui.row(this);
        testRow.addView(testBtn);
        testCol.addView(testRow);
        testCol.addView(Ui.caption(this, getString(R.string.notif_test_hint)));
        notifBody.addView(testCol);

        LinearLayout extras = card();
        LinearLayout countRow = Ui.row(this);
        Ui.pad(countRow, this, 14, 8, 14, 8);
        countRow.addView(Ui.text(this, getString(R.string.reminder_count), 14, R.color.text_primary, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView minus = Bars.pill(this, "−", false);
        minus.setOnClickListener(v -> {
            Plan.setExtraCount(this, Plan.extraCount(this) - 1);
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        });
        TextView count = Ui.text(this, PrayerTimes.digits(Plan.extraCount(this)), 15, R.color.brand, true);
        Ui.margin(count, this, 10, 0, 10, 0);
        TextView plus = Bars.pill(this, "+", false);
        plus.setOnClickListener(v -> {
            Plan.setExtraCount(this, Plan.extraCount(this) + 1);
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        });
        countRow.addView(minus);
        countRow.addView(count);
        countRow.addView(plus);
        extras.addView(countRow);

        for (int i = 0; i < Plan.extraCount(this); i++) {
            final int idx = i;
            extras.addView(Ui.divider(this));
            LinearLayout row = Ui.row(this);
            Ui.pad(row, this, 14, 8, 14, 8);

            LinearLayout col = Ui.column(this);
            TextView name = Ui.text(this, getString(R.string.reminder_n, PrayerTimes.digits(i + 1)),
                    13.5f, R.color.text_primary, false);
            TextView time = Ui.text(this, clockText(Plan.extraHour(this, i), Plan.extraMinute(this, i)),
                    12.5f, R.color.brand, true);
            time.setSingleLine(true);
            col.addView(name);
            col.addView(time);
            col.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
                Plan.setExtraTime(this, idx, h, m);
                Scheduler.schedule(this, Plan.KIND_EXTRA, idx);
                rebuildNotifications();
            }, Plan.extraHour(this, idx), Plan.extraMinute(this, idx), false).show());
            col.setMinimumWidth(Ui.dp(this, 86));
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView type = Bars.pill(this, typeLabel(Plan.extraType(this, i)), false);
            type.setSingleLine(true);
            type.setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
            type.setOnClickListener(v -> {
                String[] order = {Plan.TYPE_RANDOM, Plan.TYPE_DAILY, Plan.TYPE_FAV};
                String cur = Plan.extraType(this, idx);
                int at = 0;
                for (int k = 0; k < order.length; k++) if (order[k].equals(cur)) at = k;
                Plan.setExtraType(this, idx, order[(at + 1) % order.length]);
                rebuildNotifications();
            });
            Ui.margin(type, this, 0, 6, 0, 0);
            col.addView(type);

            Switch sw = new Switch(this);
            sw.setChecked(Plan.extraOn(this, i));
            sw.setOnCheckedChangeListener((b, on) -> {
                Plan.setExtraOn(this, idx, on);
                Scheduler.schedule(this, Plan.KIND_EXTRA, idx);
            });
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMarginStart(Ui.dp(this, 10));
            row.addView(sw, slp);
            extras.addView(row);
        }
        notifBody.addView(extras);
    }

    private String typeLabel(String type) {
        if (Plan.TYPE_DAILY.equals(type)) return getString(R.string.type_daily);
        if (Plan.TYPE_FAV.equals(type)) return getString(R.string.type_fav);
        return getString(R.string.type_random);
    }

    private String clockText(int h, int m) {
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String suffix = h < 12 ? "ص" : "م";
        return PrayerTimes.digits(h12) + ":" + PrayerTimes.digits(m < 10 ? "0" + m : String.valueOf(m)) + " " + suffix;
    }

    private void pickMethod() {
        Method[] all = Method.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) labels[i] = all[i].label;
        new AlertDialog.Builder(this)
                .setTitle(R.string.calc_method)
                .setItems(labels, (d, which) -> {
                    Plan.setMethod(this, all[which]);
                    Scheduler.rescheduleAll(this);
                    rebuildNotifications();
                })
                .show();
    }

    /** One place from the published dataset (assets/cities.json). */
    static final class Place {
        final String name;
        final String gov;
        final double lat;
        final double lon;
        final int pop;

        Place(String name, String gov, double lat, double lon, int pop) {
            this.name = name;
            this.gov = gov;
            this.lat = lat;
            this.lon = lon;
            this.pop = pop;
        }
    }

    private static java.util.List<Place> places;

    /**
     * GeoNames EG dump (populated places, PPLA/PPLA2/PPLC/PPL), CC BY 4.0,
     * downloaded 2026-12-22. Nothing here is typed from memory.
     */
    private java.util.List<Place> places() {
        if (places != null) return places;
        java.util.List<Place> out = new java.util.ArrayList<>();
        try {
            java.io.InputStream in = getAssets().open("cities.json");
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
            in.close();
            org.json.JSONObject root = new org.json.JSONObject(new String(buf.toByteArray(), "UTF-8"));
            org.json.JSONArray arr = root.optJSONArray("places");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                out.add(new Place(o.optString("n"), o.optString("g"),
                        o.optDouble("a", 0), o.optDouble("b", 0), o.optInt("p", 0)));
            }
        } catch (Exception ignored) {
        }
        places = out;
        return out;
    }

    /** Arabic-insensitive search: alef forms, yaa, taa marbuta, diacritics and tatweel. */
    private static String norm(String s) {
        if (s == null) return "";
        String t = s.trim().toLowerCase();
        t = t.replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "");
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه');
        return t;
    }

    private void pickPlace() {
        final java.util.List<Place> all = places();
        LinearLayout box = Ui.column(this);
        int pad = Ui.dp(this, 12);
        box.setPadding(pad, pad, pad, 0);

        final EditText field = new EditText(this);
        field.setHint("اكتب اسم المدينة أو المركز");
        field.setSingleLine(true);
        field.setTextSize(15);
        field.setTextColor(Ui.color(this, R.color.text_primary));
        field.setHintTextColor(Ui.color(this, R.color.text_muted));
        box.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final ListView list = new ListView(this);
 list.setVerticalScrollBarEnabled(false);   // no grey bar anywhere
        final java.util.List<Place> shown = new java.util.ArrayList<>();
        final boolean[] withMine = {true};

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.place)
                .setView(box)
                .setNegativeButton("إغلاق", null)
                .create();

        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size() + (withMine[0] ? 1 : 0); }
            @Override public Object getItem(int position) { return position; }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row = Ui.column(SettingsActivity.this);
                int h = Ui.dp(SettingsActivity.this, 14);
                row.setPadding(Ui.dp(SettingsActivity.this, 16), h, Ui.dp(SettingsActivity.this, 16), h);
                if (withMine[0] && position == 0) {
                    row.addView(Ui.text(SettingsActivity.this, getString(R.string.my_location),
                            16, R.color.brand, true));
                    return row;
                }
                Place pl = shown.get(position - (withMine[0] ? 1 : 0));
                row.addView(Ui.text(SettingsActivity.this, pl.name, 16, R.color.text_primary, false));
                row.addView(Ui.text(SettingsActivity.this, "محافظة " + pl.gov, 11.5f,
                        R.color.text_muted, false));
                return row;
            }
        };

        final Runnable filter = () -> {
            String q = norm(field.getText().toString());
            shown.clear();
            withMine[0] = q.isEmpty();
            if (q.isEmpty()) {
                // biggest places first, so the list opens on cities he knows
                java.util.List<Place> copy = new java.util.ArrayList<>(all);
                java.util.Collections.sort(copy, (a, b) -> Integer.compare(b.pop, a.pop));
                for (int i = 0; i < Math.min(200, copy.size()); i++) shown.add(copy.get(i));
            } else {
                java.util.List<Place> hits = new java.util.ArrayList<>();
                for (Place pl : all) {
                    if (norm(pl.name).contains(q) || norm(pl.gov).contains(q)) hits.add(pl);
                }
                java.util.Collections.sort(hits, (a, b) -> {
                    boolean ea = norm(a.name).equals(q), eb = norm(b.name).equals(q);
                    if (ea != eb) return ea ? -1 : 1;
                    boolean sa = norm(a.name).startsWith(q), sb = norm(b.name).startsWith(q);
                    if (sa != sb) return sa ? -1 : 1;
                    return Integer.compare(b.pop, a.pop);
                });
                for (int i = 0; i < Math.min(300, hits.size()); i++) shown.add(hits.get(i));
            }
            adapter.notifyDataSetChanged();
        };
        filter.run();
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable s) { filter.run(); }
        });

        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            dialog.dismiss();
            if (withMine[0] && position == 0) {
                useMyLocation();
                return;
            }
            Place pl = shown.get(position - (withMine[0] ? 1 : 0));
            Plan.setUseLocation(this, false);
            Plan.setCity(this, pl.name, pl.lat, pl.lon);
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        });
        box.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 380)));
        dialog.show();
    }

    /** Nearest place in the dataset to a fix, for naming what the GPS found. */
    private Place nearest(double lat, double lon) {
        Place best = null;
        double bestD = Double.MAX_VALUE;
        for (Place pl : places()) {
            double dLat = Math.toRadians(pl.lat - lat);
            double dLon = Math.toRadians(pl.lon - lon);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(pl.lat))
                    * Math.sin(dLon / 2) * Math.sin(dLon / 2);
            double d = 2 * Math.asin(Math.min(1, Math.sqrt(a)));
            if (d < bestD) { bestD = d; best = pl; }
        }
        return best;
    }

    /** The fix is what the times are computed from; the nearest name is only the label. */
    private void applyFix(double lat, double lon) {
        Plan.setUseLocation(this, true);
        Plan.setFix(this, lat, lon);
        Place near = nearest(lat, lon);
        if (near != null) Plan.setCity(this, near.name, lat, lon);
        Scheduler.rescheduleAll(this);
        rebuildNotifications();
        Toast.makeText(this, near == null ? getString(R.string.my_location) : near.name,
                Toast.LENGTH_SHORT).show();
    }

    private void useMyLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION}, 77);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;
        try {
            for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) {
        }
        if (best != null) {
            applyFix(best.getLatitude(), best.getLongitude());
            return;
        }
        // no last-known fix: ask the phone for one now
        try {
            final String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
            lm.requestSingleUpdate(provider, new android.location.LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    applyFix(location.getLatitude(), location.getLongitude());
                }
                @Override public void onStatusChanged(String p, int status, Bundle extras) { }
                @Override public void onProviderEnabled(String p) { }
                @Override public void onProviderDisabled(String p) { }
            }, null);
        } catch (Exception e) {
            Toast.makeText(this, R.string.location_denied, Toast.LENGTH_LONG).show();
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 91);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 77) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                useMyLocation();
            } else {
                Toast.makeText(this, R.string.location_denied, Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == 91) {
            rebuildNotifications();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuildNotifications();
    }
}
