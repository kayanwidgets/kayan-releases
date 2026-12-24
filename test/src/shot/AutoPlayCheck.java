package shot;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;

import com.elaraby.hadith.daily.AdhkarAuto;
import com.elaraby.hadith.daily.AutoReceiver;
import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The auto-play chain, checked where it can be checked without a phone: turning the switch on puts
 * an alarm in the alarm manager at the chosen time, and the alarm's receiver starts the player.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class AutoPlayCheck {

    @Test
    public void schedulesAndStarts() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Adhkar.load(c);
        AdhkarAuto.setMinutes(c, AdhkarAuto.MORNING, 6 * 60 + 15);
        AdhkarAuto.setOn(c, AdhkarAuto.MORNING, true);

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager sam = Shadows.shadowOf(am);
        assertTrue("an alarm must be armed once the switch is on",
                sam.getScheduledAlarms().size() > 0);
        ShadowAlarmManager.ScheduledAlarm a = null;
        for (ShadowAlarmManager.ScheduledAlarm s : sam.getScheduledAlarms()) {
            Intent saved = Shadows.shadowOf(s.operation).getSavedIntent();
            if (saved != null && AutoReceiver.NOTIFY.equals(saved.getAction())
                    && AdhkarAuto.MORNING.equals(saved.getStringExtra("which"))) {
                a = s;
                break;
            }
        }
        assertNotNull("the morning adhkar alarm must be among the armed alarms", a);
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(a.triggerAtTime);
        assertEquals("hour of the alarm", 6, at.get(Calendar.HOUR_OF_DAY));
        assertEquals("minute of the alarm", 15, at.get(Calendar.MINUTE));
        System.out.println("AUTO scheduled at " + at.getTime());

        // the receiver that the alarm fires: playback must be started, not silently dropped
        Intent play = new Intent(c, AutoReceiver.class);
        play.setAction(AutoReceiver.PLAY);
        play.putExtra("which", AdhkarAuto.MORNING);
        new AutoReceiver().onReceive(c, play);
        Intent started = Shadows.shadowOf((android.app.Application) c).getNextStartedService();
        assertNotNull("the PLAY broadcast must start the player service", started);
        assertTrue("the service must be told which list",
                AdhkarAuto.MORNING.equals(started.getStringExtra("which")));
        System.out.println("AUTO started service " + started.getComponent());
    }
}
