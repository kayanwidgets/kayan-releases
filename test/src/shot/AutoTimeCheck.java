package shot;

import android.app.AlarmManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.daily.AdhkarAuto;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * الفترة (ص/م) لازم تتبع الوقت المختار، والمساء لازم يكون مساءً، والمنبّه يتظبط على نفس الساعة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class AutoTimeCheck {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void labelsFollowTheChosenTime() {
        Context c = ctx();
        AdhkarAuto.setMinutes(c, AdhkarAuto.MORNING, 6 * 60);
        assertEquals("٦:٠٠ ص", AdhkarAuto.label(c, AdhkarAuto.MORNING));

        AdhkarAuto.setMinutes(c, AdhkarAuto.EVENING, 20 * 60);
        assertEquals("٨:٠٠ م", AdhkarAuto.label(c, AdhkarAuto.EVENING));

        AdhkarAuto.setMinutes(c, AdhkarAuto.EVENING, 12 * 60);
        assertEquals("١٢:٠٠ م", AdhkarAuto.label(c, AdhkarAuto.EVENING));

        AdhkarAuto.setMinutes(c, AdhkarAuto.EVENING, 23 * 60 + 59);
        assertEquals("١١:٥٩ م", AdhkarAuto.label(c, AdhkarAuto.EVENING));

        AdhkarAuto.setMinutes(c, AdhkarAuto.MORNING, 0);
        assertEquals("١٢:٠٠ ص", AdhkarAuto.label(c, AdhkarAuto.MORNING));
        System.out.println("AUTOTIME labels ok");
    }

    @Test
    public void eveningNeverAcceptsMorning() {
        Context c = ctx();
        // المستخدم يختار ٨ في منتقي، والمفروض الصف يصلّحها لـ٨ مساءً
        assertEquals(20 * 60, AdhkarAuto.normalize(AdhkarAuto.EVENING, 8 * 60));
        assertEquals(12 * 60, AdhkarAuto.normalize(AdhkarAuto.EVENING, 0));
        assertEquals(18 * 60, AdhkarAuto.normalize(AdhkarAuto.EVENING, 18 * 60));
        // والصباح العكس
        assertEquals(8 * 60, AdhkarAuto.normalize(AdhkarAuto.MORNING, 20 * 60));
        assertEquals(0, AdhkarAuto.normalize(AdhkarAuto.MORNING, 12 * 60));
        assertEquals(6 * 60, AdhkarAuto.normalize(AdhkarAuto.MORNING, 6 * 60));

        AdhkarAuto.setMinutes(c, AdhkarAuto.EVENING, 8 * 60);
        assertEquals("٨:٠٠ م", AdhkarAuto.label(c, AdhkarAuto.EVENING));
        System.out.println("AUTOTIME evening-normalize ok");
    }

    @Test
    public void legacyMorningValueIsCorrectedOnRead() {
        Context c = ctx();
        // الحالة اللي على جهازه: المساء مخزّن ٨:٠٠ ص من نسخة قديمة
        c.getSharedPreferences("adhkar_auto", Context.MODE_PRIVATE)
                .edit().putInt("evening_min", 8 * 60).apply();
        assertEquals(20 * 60, AdhkarAuto.minutes(c, AdhkarAuto.EVENING));
        assertEquals("٨:٠٠ م", AdhkarAuto.label(c, AdhkarAuto.EVENING));
        assertEquals(20 * 60, c.getSharedPreferences("adhkar_auto", Context.MODE_PRIVATE)
                .getInt("evening_min", -1));
        System.out.println("AUTOTIME legacy-fix ok");
    }

    @Test
    public void alarmIsSetAtTheChosenEveningHour() {
        Context c = ctx();
        AdhkarAuto.setMinutes(c, AdhkarAuto.EVENING, 20 * 60);
        AdhkarAuto.setOn(c, AdhkarAuto.EVENING, true);
        AdhkarAuto.schedule(c, AdhkarAuto.EVENING);

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager sam = Shadows.shadowOf(am);
        ShadowAlarmManager.ScheduledAlarm next = sam.getNextScheduledAlarm();
        assertNotNull("مفيش منبّه اتظبط", next);
        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(next.triggerAtTime);
        System.out.println("AUTOTIME alarm hour=" + at.get(Calendar.HOUR_OF_DAY)
                + " minute=" + at.get(Calendar.MINUTE)
                + " now=" + Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + ":"
                + Calendar.getInstance().get(Calendar.MINUTE));
        assertEquals(20, at.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, at.get(Calendar.MINUTE));
        System.out.println("AUTOTIME alarm ok");
    }
}
