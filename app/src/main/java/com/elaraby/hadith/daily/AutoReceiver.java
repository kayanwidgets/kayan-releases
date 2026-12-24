package com.elaraby.hadith.daily;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.R;

/** The two beats of the daily adhkar: the notification, and five minutes later the playback. */
public class AutoReceiver extends BroadcastReceiver {

    public static final String NOTIFY = "com.elaraby.hadith.AUTO_NOTIFY";
    public static final String PLAY = "com.elaraby.hadith.AUTO_PLAY";

    public static final String CHANNEL = "adhkar_auto";
    public static final int NOTIF_ID = 7301;

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        String which = intent == null ? AdhkarAuto.MORNING : intent.getStringExtra("which");
        if (which == null) which = AdhkarAuto.MORNING;
        if (NOTIFY.equals(action)) {
            try {
                notifyNow(c, which);
            } catch (Exception ignored) {
            }
            AdhkarAuto.scheduleGrace(c, which);
            AdhkarAuto.schedule(c, which);       // tomorrow's
        } else if (PLAY.equals(action)) {
            // أندرويد ١٢+ بيرفض بدء foreground service من الخلفية إلا لو الطلب جاي من منبّه
            // مضبوط (exact alarm). بنحط إشعار الدوسة **قبل** المحاولة كشبكة أمان: لو النظام
            // سمح بالتشغيل بنلغيه، ولو رفضه المستخدم لاقي دوسة واحدة تشغّل نفس الأذكار.
            boolean safety = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    notifyCouldNotStart(c, which);
                    safety = true;
                } catch (Exception ignored) {
                }
            }
            boolean started = false;
            try {
                Intent svc = new Intent(c, AdhkarPlayService.class);
                svc.putExtra("which", which);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(svc);
                else c.startService(svc);
                started = true;
            } catch (Throwable t) {
                // Never fail silently: the reader keeps the notification whose tap starts the run.
                try {
                    if (!safety) notifyCouldNotStart(c, which);
                } catch (Exception ignored) {
                }
            }
            if (started && safety) {
                try {
                    NotificationManager nm = (NotificationManager)
                            c.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) nm.cancel(NOTIF_ID + 1);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** The run could not start on its own: one tap starts it, from the foreground. */
    public static void notifyCouldNotStart(Context c, String which) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "الأذكار في وقتها",
                    NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent play = new Intent(c, AutoReceiver.class);
        play.setAction(PLAY);
        play.putExtra("which", which);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        // رمز طلب مختلف لكل قائمة: برمز واحد كان المساء والصباح يتبادلا الـextras
        int rc = 21 + (AdhkarAuto.MORNING.equals(which) ? 0 : 1);
        PendingIntent pi = PendingIntent.getBroadcast(c, rc, play, flags);
        boolean morning = AdhkarAuto.MORNING.equals(which);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(morning ? "أذكار الصباح" : "أذكار المساء")
                .setContentText("اضغط لبدء التشغيل")
                .setStyle(new Notification.BigTextStyle().bigText(
                        "النظام منع البدء التلقائي في الخلفية. اضغط هنا ليبدأ التشغيل الآن."))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
        try {
            nm.notify(NOTIF_ID + 1, n);
        } catch (SecurityException ignored) {
        }
    }

    /** «أذكار الصباح» with the one line that says what happens if he does nothing. */
    public static void notifyNow(Context c, String which) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "الأذكار في وقتها",
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("تنبيه بموعد أذكار الصباح والمساء، ويبدأ التشغيل بعده");
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
        boolean morning = AdhkarAuto.MORNING.equals(which);
        String title = morning ? "أذكار الصباح" : "أذكار المساء";
        String body = "يفتح التشغيل تلقائيًا بعد " + com.elaraby.hadith.tasbih.Digits.ar(AdhkarAuto.GRACE_MINUTES)
                + " دقائق إن لم تفتح التطبيق";

        // الضغط يفتح القائمة اللي التنبيه عنها، مش الرئيسية (كان بيفتح الرئيسية فيرجع للصباح)
        Intent open = new Intent(c, com.elaraby.hadith.AdhkarChapterActivity.class);
        open.putExtra(com.elaraby.hadith.AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        open.putExtra(com.elaraby.hadith.AdhkarChapterActivity.EXTRA_FILTER, which);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 11 + (morning ? 0 : 1), open, flags);

        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
        try {
            nm.notify(NOTIF_ID, n);
        } catch (SecurityException ignored) {
        }
    }
}
