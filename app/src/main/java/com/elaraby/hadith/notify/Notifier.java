package com.elaraby.hadith.notify;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.R;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.prayer.PrayerTimes;

/** Builds every reminder notification: a short title, and the hadith under it. */
public final class Notifier {

    /**
     * The reminders channel. Its id carries a version on purpose: a channel's importance is
     * frozen the moment it is created on the phone, so a channel made earlier at default
     * importance can never be raised to heads-up by changing code. A new id gets the new
     * importance, and the old one is removed so he does not see two of the same thing.
     */
    public static final String CHANNEL = "reminders_v2";
    private static final String OLD_CHANNEL = "reminders";

    private Notifier() {}

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                c.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription(c.getString(R.string.notif_channel_desc));
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 250, 150, 250});
        ch.enableLights(true);
        ch.setShowBadge(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        android.media.AudioAttributes attrs = new android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        ch.setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, attrs);
        nm.createNotificationChannel(ch);
        try {                       // the old, silent channel is retired
            if (nm.getNotificationChannel(OLD_CHANNEL) != null) nm.deleteNotificationChannel(OLD_CHANNEL);
        } catch (Throwable ignored) {
        }
    }

    /** A separate channel so the tasbih goal never mixes with the hadith reminders. */
    public static final String CHANNEL_ADHKAR = "adhkar_done";

    /** Its own high channel, so «تم بفضل الله» can pop a banner over any app. */
    public static void ensureAdhkarChannel(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ADHKAR,
                "إتمام الأذكار", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("تنبيه عند إتمام أذكار الصباح أو المساء");
        ch.enableVibration(true);
        ch.setShowBadge(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    public static final String CHANNEL_TASBIH = "tasbih";

    public static void ensureTasbihChannel(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_TASBIH,
                "السبحة", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("تنبيه عند إتمام عدد التسبيحات");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    /** Reaching the target: one notification, tapped opens the tasbih. */
    public static void tasbihGoal(Context c, int target) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            ensureTasbihChannel(c);
            Intent open = new Intent(c, com.elaraby.hadith.TasbihActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, 200, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(c, CHANNEL_TASBIH) : new Notification.Builder(c);
            b.setContentTitle("تم بفضل الله")
                    .setContentText("أتممت " + com.elaraby.hadith.prayer.PrayerTimes.digits(String.valueOf(target))
                            + " تسبيحة")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setDefaults(Notification.DEFAULT_VIBRATE)
                    .setContentIntent(pi);
            nm.notify(2001, b.build());
        } catch (Throwable ignored) {
        }
    }

    /** The whole chapter is finished: one notification, tapped opens the adhkar library. */
    public static void adhkarDone(Context c, String chapterTitle) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            ensureAdhkarChannel(c);
            Intent open = new Intent(c, com.elaraby.hadith.AdhkarActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, 201, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(c, CHANNEL_ADHKAR) : new Notification.Builder(c);
            b.setContentTitle("تم بفضل الله")
                    .setContentText(chapterTitle == null || chapterTitle.isEmpty()
                            ? "أتممت الأذكار" : "أتممت " + chapterTitle)
                    .setSmallIcon(R.drawable.ic_notif)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setDefaults(Notification.DEFAULT_VIBRATE)
                    .setContentIntent(pi);
            nm.notify(2002, b.build());
        } catch (Throwable ignored) {
        }
    }

    /** kind: Plan.KIND_PRAYER / KIND_PRE / KIND_EXTRA; index: prayer or reminder number. */
    public static void show(Context c, String kind, int index) {
        show(c, kind, index, false);
    }

    /**
     * The «جرّب الإشعار» button goes through this same method, with force = true, so what he
     * sees in the test is exactly what the alarm will produce later: same channel, same
     * priority, same sound.
     */
    public static void show(Context c, String kind, int index, boolean force) {
        if (!force && !Plan.master(c)) return;
        String type = Plan.KIND_EXTRA.equals(kind) ? Plan.extraType(c, index) : Plan.TYPE_RANDOM;
        Hadith h = UniqueHadith.next(c, type);

        // a prayer alert carries a ذكر: أذكار الصباح after Fajr, أذكار المساء after Maghrib,
        // and أذكار ما بعد الصلاة after the other three. With no adhkar data it falls back to
        // the hadith it used before, so the alarm is never empty.
        Pick pick = Plan.KIND_PRAYER.equals(kind) ? pickDhikr(c, index) : null;
        if (h == null && pick == null) return;   // no data: stay silent rather than alert with nothing

        String title = title(c, kind, index);
        String body = pick != null ? pick.dhikr.textFor(pick.which) : h.text;
        String shortBody = body.length() > 220 ? body.substring(0, 220).trim() + "…" : body;

        Intent open;
        if (pick != null) {
            open = new Intent(c, com.elaraby.hadith.AdhkarChapterActivity.class);
            open.putExtra(com.elaraby.hadith.AdhkarChapterActivity.EXTRA_CHAPTER, pick.chapter);
            open.putExtra(com.elaraby.hadith.AdhkarChapterActivity.EXTRA_INDEX, pick.index);
        } else {
            open = new Intent(c, HadithDetailActivity.class);
            open.putExtra(HadithDetailActivity.EXTRA_ID, h.id);
        }
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 100 + index, open, flags);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(c);

        boolean prayer = Plan.KIND_PRAYER.equals(kind) || Plan.KIND_PRE.equals(kind);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        if (prayer) {
            // a prayer time is an alarm, not a note: it asks for the screen, and on the lock
            // screen too. Android may refuse the full-screen part (14+ restricts it to alarm
            // apps), in which case the same notification still arrives as a heads-up banner.
            b.setFullScreenIntent(pi, true);
            b.setCategory(Notification.CATEGORY_ALARM);
        }
        String big = body;
        if (pick != null) {
            StringBuilder sb = new StringBuilder(body.trim());
            if (pick.dhikr.countText != null) sb.append("\n").append(pick.dhikr.countText.trim());
            if (pick.dhikr.grade != null) sb.append("\n").append(pick.dhikr.grade);
            if (pick.dhikr.reference != null) sb.append("\n").append(pick.dhikr.reference.trim());
            big = sb.toString();
        }
        b.setContentTitle(title)
                .setContentText(shortBody)
                .setStyle(new Notification.BigTextStyle().bigText(big))
                .setSmallIcon(R.drawable.ic_notif)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(prayer ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis());
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            // before 8.0 the channel does not exist, so the builder itself must ask for sound
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        nm.notify(notifId(kind, index), b.build());
    }

    /** true when the channel is still set to pop a banner, rather than sit in the shade */
    public static boolean headsUp(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return true;
        NotificationChannel ch = nm.getNotificationChannel(CHANNEL);
        return ch == null || ch.getImportance() >= NotificationManager.IMPORTANCE_HIGH;
    }

    /** the one row where he can put the banner back if he (or the system) turned it down */
    public static void openChannelSettings(android.app.Activity a) {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
            i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            i.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, CHANNEL);
            a.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    /** «جرّب الإشعار»: a real reminder, right now, down the same road as a scheduled one. */
    public static void testNow(Context c) {
        show(c, Plan.KIND_EXTRA, 0, true);
    }

    /** the dhikr a prayer alert carries, and where to open it */
    public static final class Pick {
        public final int chapter;
        public final int index;
        public final com.elaraby.hadith.data.Adhkar.Dhikr dhikr;
        /** «morning» أو «evening»: الصيغة اللي وقتها */
        public final String which;

        Pick(int chapter, int index, com.elaraby.hadith.data.Adhkar.Dhikr dhikr, String which) {
            this.chapter = chapter;
            this.index = index;
            this.dhikr = dhikr;
            this.which = which;
        }
    }

    /**
     * Fajr and Maghrib carry the morning and evening adhkar (ch. 27, the book's one chapter for
     * both). The other three carry the after-salah adhkar (ch. 25), leaving out the two records
     * the dataset itself marks for Fajr or Maghrib only. The choice moves on with the day, so
     * the same prayer does not always show the same line.
     */
    public static Pick pickDhikr(Context c, int prayer) {
        try {
            com.elaraby.hadith.data.Adhkar.load(c);
            int chap = (prayer == 0 || prayer == 3) ? 27 : 25;   // 0 Fajr, 3 Maghrib
            com.elaraby.hadith.data.Adhkar.Chapter ch = com.elaraby.hadith.data.Adhkar.chapter(chap);
            if (ch == null || ch.items.isEmpty()) return null;
            // الصيغة اللي وقتها: الفجر صباح، المغرب مساء
            String which = chap == 27 ? (prayer == 0 ? "morning" : prayer == 3 ? "evening" : null) : null;
            java.util.List<com.elaraby.hadith.data.Adhkar.Dhikr> src =
                    which != null ? ch.items(which) : ch.items;
            java.util.List<Integer> pool = new java.util.ArrayList<>();
            for (int i = 0; i < src.size(); i++) {
                com.elaraby.hadith.data.Adhkar.Dhikr d = src.get(i);
                if (d.isInstruction()) continue;
                if (chap == 25 && ("dhikr-082".equals(d.id) || "dhikr-083".equals(d.id))) continue;
                pool.add(i);
            }
            if (pool.isEmpty()) return null;
            java.util.Calendar k = java.util.Calendar.getInstance();
            int day = k.get(java.util.Calendar.DAY_OF_YEAR);
            int at = pool.get((day + prayer) % pool.size());
            com.elaraby.hadith.data.Adhkar.Dhikr pick = src.get(at);
            int idx = ch.items.indexOf(pick);
            if (idx < 0) idx = at;
            return new Pick(chap, idx, pick, which);
        } catch (Throwable t) {
            return null;
        }
    }

    static int notifId(String kind, int index) {
        int base = Plan.KIND_PRAYER.equals(kind) ? 5100
                : Plan.KIND_PRE.equals(kind) ? 5200 : 5300;
        return base + index;
    }

    static String title(Context c, String kind, int index) {
        if (Plan.KIND_PRAYER.equals(kind)) {
            return "حان وقت صلاة " + PrayerTimes.NAMES[index];
        }
        if (Plan.KIND_PRE.equals(kind)) {
            return "قبل أذان " + PrayerTimes.NAMES[index] + " بـ "
                    + PrayerTimes.digits(Plan.preAdhan(c)) + " دقيقة";
        }
        String type = Plan.extraType(c, index);
        if (Plan.TYPE_DAILY.equals(type)) return "حديث اليوم";
        if (Plan.TYPE_FAV.equals(type)) return "من المفضلة";
        return "حديث من الصحيحين";
    }
}
