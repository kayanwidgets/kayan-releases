package shot;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.widget.FrameLayout;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.daily.AdhkarPlayService;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * «وبرضوا اما خلصت الاذكار مفيش حاجه طلعت»: the card and the notification must both appear when
 * the last record of the list is finished, whether he tapped it or the recording ran to the end.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class FinishCheck {

    @Test public void cardAndNotificationWhenTheListEnds() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Adhkar.load(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager sh = Shadows.shadowOf(nm);

        // ١) آخر ذكر بيتخلص بالدوس: الكارت لازم يظهر
        Intent i = new Intent(c, AdhkarChapterActivity.class);
        i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        i.putExtra(AdhkarChapterActivity.EXTRA_FILTER, "morning");
        AdhkarChapterActivity a = Robolectric.buildActivity(AdhkarChapterActivity.class, i)
                .create().start().resume().get();
        Method tap = AdhkarChapterActivity.class.getDeclaredMethod("tap", Adhkar.Dhikr.class);
        tap.setAccessible(true);
        List<Adhkar.Dhikr> ordered = AdhkarOrder.apply(c, 27, "morning",
                Adhkar.chapter(27).items("morning"));
        for (Adhkar.Dhikr d : ordered) {
            if (d.isInstruction()) continue;
            int t = Math.max(1, d.target);
            for (int k = 0; k < t; k++) tap.invoke(a, d);
        }
        FrameLayout root = a.findViewById(android.R.id.content);
        int kids = root == null ? -1 : root.getChildCount();
        Notification done = sh.getNotification(2002);
        System.out.println("FINISH afterTaps contentChildren=" + kids
                + " doneNotif=" + (done != null) + " channel=" + (done == null ? "-" : done.getChannelId()));
        assertTrue("the done card is on the screen", kids >= 2);
        assertNotNull("the done notification went out", done);

        // ٢) التشغيل الصوتي لما يوصل لآخر ذكر: نفس الإشعار، من غير ما التطبيق يبقى مفتوح
        nm.cancelAll();
        Intent s = new Intent(c, AdhkarPlayService.class);
        s.putExtra("filter", "morning");
        AdhkarPlayService svc = Robolectric.buildService(AdhkarPlayService.class, s).create().get();
        svc.onStartCommand(s, 0, 1);
        Field at = AdhkarPlayService.class.getDeclaredField("at");
        at.setAccessible(true);
        at.setInt(svc, 999);
        Method pc = AdhkarPlayService.class.getDeclaredMethod("playCurrent");
        pc.setAccessible(true);
        pc.invoke(svc);
        Notification n2 = sh.getNotification(2002);
        System.out.println("FINISH afterAudio doneNotif=" + (n2 != null)
                + " channel=" + (n2 == null ? "-" : n2.getChannelId()));
        assertNotNull("the audio run ends with the same notification", n2);
    }
}
