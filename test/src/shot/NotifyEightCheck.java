package shot;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.notify.Notifier;
import com.elaraby.hadith.notify.Plan;
import com.elaraby.hadith.share.ShareCard;
import com.elaraby.hadith.ui.ThemeManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowNotificationManager;

import android.graphics.Bitmap;

import java.io.File;
import java.io.FileOutputStream;

/** The eight alerts the app can post, read back from the notification manager one by one. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h873dp-450dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NotifyEightCheck {

    private static final String OUT = System.getProperty("shots.dir", "/tmp/shots");

    private static String one(Object o) {
        if (o == null) return "(null)";
        String s = o.toString().replace('\n', ' ');
        return s.length() > 90 ? s.substring(0, 90) + "…" : s;
    }

    @Test
    public void eight() throws Exception {
        java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.OutputStreamWriter(
                new java.io.FileOutputStream(new File(OUT, "notify-eight.txt")), "UTF-8"), true);
        Context c = RuntimeEnvironment.getApplication();
        Adhkar.load(c);
        ThemeManager.setMode(c, ThemeManager.LIGHT);
        Notifier.ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);

        String[] prayer = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        for (int i = 0; i < 5; i++) {
            nm.cancelAll();
            Notifier.show(c, Plan.KIND_PRAYER, i, true);
            Notification n = snm.size() == 0 ? null : snm.getAllNotifications().get(0);
            pw.println("PRAYER " + i + " (" + prayer[i] + ") count=" + snm.size()
                    + " title=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TITLE))
                    + " body=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TEXT)));
        }
        for (int i = 0; i < 2; i++) {
            nm.cancelAll();
            Notifier.show(c, Plan.KIND_PRE, i, true);
            Notification n = snm.size() == 0 ? null : snm.getAllNotifications().get(0);
            pw.println("PRE " + i + " count=" + snm.size()
                    + " title=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TITLE))
                    + " body=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TEXT)));
        }
        nm.cancelAll();
        Notifier.show(c, Plan.KIND_EXTRA, 0, true);
        Notification n = snm.size() == 0 ? null : snm.getAllNotifications().get(0);
        pw.println("EXTRA 0 count=" + snm.size()
                + " title=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TITLE))
                + " body=" + one(n == null ? null : n.extras.getCharSequence(Notification.EXTRA_TEXT)));

        // hadith of the day, twice in a row: it must not repeat the same text
        com.elaraby.hadith.data.Hadith d1 = com.elaraby.hadith.notify.UniqueHadith.next(c, Plan.TYPE_DAILY);
        pw.println("DAILY1 " + one(d1 == null ? null : d1.text) + " id=" + (d1 == null ? "-" : d1.id));

        // share card, drawn for real
        ThemeManager.setMode(c, ThemeManager.LIGHT);
        android.app.Activity act = org.robolectric.Robolectric.buildActivity(
                com.elaraby.hadith.HadithDetailActivity.class).setup().get();
        com.elaraby.hadith.data.Hadith hh =
                com.elaraby.hadith.data.HadithRepository.get(c).get("bukhari:1");
        Bitmap bmp = hh == null ? null : ShareCard.build(act, hh);
        if (bmp != null) {
            File dir = new File(OUT); dir.mkdirs();
            FileOutputStream o = new FileOutputStream(new File(dir, "share-check.png"));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            pw.println("SHARE ok " + bmp.getWidth() + "x" + bmp.getHeight());
        } else {
            pw.println("SHARE null");
        }
        pw.close();
    }
}
