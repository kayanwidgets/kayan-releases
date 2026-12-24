package shot;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.daily.AdhkarAuto;
import com.elaraby.hadith.daily.AutoReceiver;
import com.elaraby.hadith.daily.BootReceiver;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import static org.junit.Assert.assertTrue;

/**
 * المنبّهات لا تعيش بعد إعادة التشغيل: لازم BOOT_COMPLETED يرجّع منبّه الأذكار.
 * وشرطها إن الـreceiver يقدر يستقبل بث النظام (exported=true مع RECEIVE_BOOT_COMPLETED).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class BootRescheduleCheck {

    @Test
    public void bootPutsTheAdhkarAlarmBack() {
        Context c = ApplicationProvider.getApplicationContext();
        AdhkarAuto.setOn(c, AdhkarAuto.MORNING, true);
        AdhkarAuto.cancel(c, AdhkarAuto.MORNING);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager sam = Shadows.shadowOf(am);
        int before = sam.getScheduledAlarms().size();

        new BootReceiver().onReceive(c, new Intent(Intent.ACTION_BOOT_COMPLETED));

        int after = sam.getScheduledAlarms().size();
        System.out.println("BOOT alarms before=" + before + " after=" + after);
        assertTrue("BOOT_COMPLETED لازم يرجّع منبّه الأذكار", after > before);
    }

    @Test
    public void receiverIsReachableFromTheSystem() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        android.content.pm.ActivityInfo ai = c.getPackageManager().getReceiverInfo(
                new android.content.ComponentName(c, BootReceiver.class), 0);
        System.out.println("BOOT exported=" + ai.exported);
        assertTrue("منبّه الإقلاع لازم يكون exported=true عشان بث النظام يوصله", ai.exported);
    }
}
