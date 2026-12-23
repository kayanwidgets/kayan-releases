package shot;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import com.elaraby.hadith.App;
import com.elaraby.hadith.daily.DailyScheduler;
import com.elaraby.hadith.notify.Notifier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * «It arrives on screen with sound» is a property of the channel, not of the wording:
 * importance must be HIGH (heads-up) and a sound must be set. Checked here on the channels
 * the app itself creates, on the Android version that freezes them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ChannelCheck {

    @Test public void channelsAreHeadsUpWithSound() {
        Context c = RuntimeEnvironment.getApplication();
        Notifier.ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);

        NotificationChannel daily = nm.getNotificationChannel(DailyScheduler.CHANNEL_ID);
        assertNotNull("daily channel must exist", daily);
        assertEquals("daily channel must be heads-up",
                NotificationManager.IMPORTANCE_HIGH, daily.getImportance());
        assertNotNull("daily channel must carry a sound", daily.getSound());

        NotificationChannel reminders = nm.getNotificationChannel(Notifier.CHANNEL);
        assertNotNull("reminders channel must exist", reminders);
        assertEquals("reminders channel must be heads-up",
                NotificationManager.IMPORTANCE_HIGH, reminders.getImportance());
        assertNotNull("reminders channel must carry a sound", reminders.getSound());

        System.out.println("CHANNELCHECK daily=" + daily.getImportance() + " sound=" + daily.getSound()
                + " reminders=" + reminders.getImportance() + " sound=" + reminders.getSound());
    }
}
