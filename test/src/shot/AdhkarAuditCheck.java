package shot;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.elaraby.hadith.data.Adhkar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * جدول أذكار الصباح والمساء كما يقرأه التطبيق: العدد المخزّن، والعدد الذي يفهمه التطبيق،
 * والصيغة (صباح/مساء)، والتسجيل. ومعه شرطان: صيغة المساء تُعرض، وتسجيل الصباح لا يُشغَّل عليها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w393dp-h830dp-xxhdpi")
public class AdhkarAuditCheck {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private static String cut(String s, int n) {
        if (s == null) return "";
        String t = s.replace('\n', ' ').trim();
        return t.length() <= n ? t : t.substring(0, n) + "…";
    }

    @Test
    public void table() {
        Context c = ctx();
        Adhkar.load(c);
        Adhkar.Chapter ch = Adhkar.chapter(27);
        System.out.println("AUDIT chapter=" + ch.num + " items=" + ch.items.size());

        for (String which : new String[]{"morning", "evening"}) {
            List<Adhkar.Dhikr> list = ch.items(which);
            System.out.println("AUDIT list=" + which + " count=" + list.size());
            int n = 0;
            for (Adhkar.Dhikr d : list) {
                n++;
                System.out.println("AUDIT|" + which + "|" + n + "|" + d.id + "|"
                        + (d.countText == null ? "-" : d.countText.replace('|', '/')) + "|"
                        + d.target + "|" + d.countLabel() + "|"
                        + (d.audio == null ? "-" : d.audio) + "|"
                        + (d.eveningText != null && !d.eveningText.trim().isEmpty() ? "EVENING_TEXT" : "") + "|"
                        + cut(d.textFor(which), 46));
            }
        }
    }

    @Test
    public void eveningWordingIsUsedAndMorningAudioIsNot() {
        Context c = ctx();
        Adhkar.load(c);
        Adhkar.Chapter ch = Adhkar.chapter(27);
        List<Adhkar.Dhikr> evening = ch.items("evening");
        int withEveningText = 0, withoutAudio = 0;
        for (Adhkar.Dhikr d : evening) {
            boolean hasEvening = d.eveningText != null && !d.eveningText.trim().isEmpty();
            if (hasEvening) {
                withEveningText++;
                assertEquals("المساء لازم يعرض صيغة المساء: " + d.id, d.eveningText, d.textFor("evening"));
                // صار للمساء تسجيله الخاص (‎-2.mp3‎ من نفس المصدر)، والممنوع هو تسجيل الصباح
                assertTrue("المساء له تسجيله: " + d.id, d.hasAudioFor("evening"));
                assertTrue("تسجيل المساء منفصل عن الصباح: " + d.id,
                        !d.audioFor("evening").equals(d.audio));
                assertTrue("اسم تسجيل المساء ينتهي بـ -2.mp3: " + d.id,
                        d.audioFor("evening").endsWith("-2.mp3"));
                withoutAudio++;
            } else {
                assertEquals("من غير صيغة مساء يبقى النص نفسه: " + d.id, d.text, d.textFor("evening"));
                assertTrue("التسجيل يبقى متاحًا: " + d.id, d.hasAudioFor("evening"));
            }
        }
        System.out.println("AUDIT evening=" + evening.size() + " withEveningText=" + withEveningText
                + " audioSkipped=" + withoutAudio);

        // وفي الصباح كل التسجيلات متاحة كما هي
        for (Adhkar.Dhikr d : ch.items("morning")) {
            if (d.audio != null) assertTrue("الصباح: التسجيل متاح " + d.id, d.hasAudioFor("morning"));
        }
        System.out.println("AUDIT morning audio ok");
    }
}
