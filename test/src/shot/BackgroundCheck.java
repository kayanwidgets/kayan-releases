package shot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.daily.AdhkarPlayService;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.notify.Notifier;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Playback runs in a foreground service with a stop action, and «تم بفضل الله» sits on a high
 * channel, which is what lets Android pop it as a banner.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class BackgroundCheck {

    @Test public void foregroundPlaybackAndHighChannel() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Adhkar.load(c);
        List<Adhkar.Dhikr> list = Adhkar.chapter(27).items("morning");
        String first = null;
        for (Adhkar.Dhikr d : list) { if (d.audio != null) { first = d.id; break; } }
        assertNotNull("a morning record with audio", first);

        Intent i = new Intent(c, AdhkarPlayService.class);
        i.putExtra("filter", "morning");
        i.putExtra("start_id", first);
        AdhkarPlayService svc = Robolectric.buildService(AdhkarPlayService.class, i).create().get();
        svc.onStartCommand(i, 0, 1);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager sh = Shadows.shadowOf(nm);
        Notification n = sh.getNotification(7302);
        assertNotNull("the running notification", n);
        assertTrue("it has a stop action", n.actions != null && n.actions.length == 1);
        String stopTitle = String.valueOf(n.actions[0].title);
        System.out.println("BG running=" + AdhkarPlayService.running + " stopAction=" + stopTitle
                + " channel=" + n.getChannelId());
        assertTrue("the stop action says إيقاف", stopTitle.contains("إيقاف"));

        // الدوسة على الإشعار تفتح كارت الذكر اللي بيتشغّل، مش الرئيسية
        Intent ci = Shadows.shadowOf(n.contentIntent).getSavedIntent();
        String target = ci.getComponent() == null ? "?" : ci.getComponent().getClassName();
        String openId = ci.getStringExtra(AdhkarChapterActivity.EXTRA_ID);
        String openFilter = ci.getStringExtra(AdhkarChapterActivity.EXTRA_FILTER);
        System.out.println("BG tapTarget=" + target + " id=" + openId + " filter=" + openFilter);
        assertEquals("the tap opens the adhkar card", AdhkarChapterActivity.class.getName(), target);
        assertEquals("it opens the record that is playing", first, openId);
        assertEquals("on the same list", "morning", openFilter);

        // and the card really opens on that record
        String mid = null;
        int seen = 0;
        for (Adhkar.Dhikr d : list) { if (d.audio != null && ++seen == 5) { mid = d.id; break; } }
        assertNotNull("a fifth record with audio", mid);
        Intent card = new Intent(c, AdhkarChapterActivity.class);
        card.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        card.putExtra(AdhkarChapterActivity.EXTRA_FILTER, "morning");
        card.putExtra(AdhkarChapterActivity.EXTRA_ID, mid);
        AdhkarChapterActivity act = Robolectric.buildActivity(AdhkarChapterActivity.class, card).create().get();
        java.lang.reflect.Field f = AdhkarChapterActivity.class.getDeclaredField("index");
        f.setAccessible(true);
        int idx = (int) f.get(act);
        java.util.List<Adhkar.Dhikr> ordered =
                com.elaraby.hadith.data.AdhkarOrder.apply(c, 27, "morning", Adhkar.chapter(27).items("morning"));
        System.out.println("BG openedIndex=" + idx + " id=" + ordered.get(idx).id + " wanted=" + mid);
        assertEquals("the card is the record the notification named", mid, ordered.get(idx).id);

        Notifier.adhkarDone(c, "أذكار الصباح");
        Notification done = sh.getNotification(2002);
        assertNotNull("the done notification", done);
        NotificationChannel ch = nm.getNotificationChannel("adhkar_done");
        assertNotNull("the adhkar channel", ch);
        System.out.println("BG doneChannel=" + done.getChannelId()
                + " importance=" + ch.getImportance()
                + " lockscreen=" + ch.getLockscreenVisibility()
                + " title=" + done.extras.getCharSequence(Notification.EXTRA_TITLE));
        assertEquals(NotificationManager.IMPORTANCE_HIGH, ch.getImportance());
    }
}
