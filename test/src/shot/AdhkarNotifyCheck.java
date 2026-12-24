package shot;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.daily.AdhkarAuto;
import com.elaraby.hadith.daily.AutoReceiver;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;
import org.robolectric.shadows.ShadowPendingIntent;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * ضغطة الإشعار لازم تفتح القائمة اللي التنبيه عنها (صباح/مساء)، ولازم الصباح والمساء
 * يكون لهم PendingIntent منفصل عشان ما يتبادلوش البيانات.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class AdhkarNotifyCheck {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private Intent tapTarget(Notification n) {
        assertNotNull("الإشعار من غير contentIntent", n.contentIntent);
        ShadowPendingIntent sp = Shadows.shadowOf(n.contentIntent);
        return sp.getSavedIntent();
    }

    @Test
    public void reminderOpensItsOwnList() {
        Context c = ctx();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);

        AutoReceiver.notifyNow(c, AdhkarAuto.EVENING);
        Notification evening = snm.getNotification(AutoReceiver.NOTIF_ID);
        assertNotNull(evening);
        Intent ev = tapTarget(evening);
        System.out.println("NOTIF evening -> " + ev.getComponent().flattenToShortString()
                + " filter=" + ev.getStringExtra(AdhkarChapterActivity.EXTRA_FILTER)
                + " chapter=" + ev.getIntExtra(AdhkarChapterActivity.EXTRA_CHAPTER, -1));
        assertEquals(AdhkarChapterActivity.class.getName(), ev.getComponent().getClassName());
        assertEquals("evening", ev.getStringExtra(AdhkarChapterActivity.EXTRA_FILTER));
        assertEquals(27, ev.getIntExtra(AdhkarChapterActivity.EXTRA_CHAPTER, -1));

        AutoReceiver.notifyNow(c, AdhkarAuto.MORNING);
        Notification morning = snm.getNotification(AutoReceiver.NOTIF_ID);
        Intent mo = tapTarget(morning);
        System.out.println("NOTIF morning -> " + mo.getComponent().flattenToShortString()
                + " filter=" + mo.getStringExtra(AdhkarChapterActivity.EXTRA_FILTER));
        assertEquals(AdhkarChapterActivity.class.getName(), mo.getComponent().getClassName());
        assertEquals("morning", mo.getStringExtra(AdhkarChapterActivity.EXTRA_FILTER));
    }

    @Test
    public void theTwoListsDoNotShareTheTapIntent() {
        Context c = ctx();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);

        AutoReceiver.notifyCouldNotStart(c, AdhkarAuto.MORNING);
        AutoReceiver.notifyCouldNotStart(c, AdhkarAuto.EVENING);
        Notification evening = snm.getNotification(AutoReceiver.NOTIF_ID + 1);
        Intent ev = tapTarget(evening);
        System.out.println("NOTIF could-not-start evening which="
                + ev.getStringExtra("which"));
        assertEquals("evening", ev.getStringExtra("which"));

        AutoReceiver.notifyCouldNotStart(c, AdhkarAuto.MORNING);
        Notification morning = snm.getNotification(AutoReceiver.NOTIF_ID + 1);
        Intent mo = tapTarget(morning);
        System.out.println("NOTIF could-not-start morning which=" + mo.getStringExtra("which"));
        assertEquals("morning", mo.getStringExtra("which"));
    }
}
