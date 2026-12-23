package com.elaraby.hadith.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * The topics index. Every topic is a word that already appears in a book or
 * chapter title in the bundled database: nothing is added and nothing is
 * inferred, so a topic can only lead to chapters the source itself names.
 */
public final class Topics {

    public static final class Topic {
        public String name = "";
        public int chapters, hadiths;
    }

    /** name, then the word roots it matches. */
    private static final String[][] TABLE = {
            {"الطهارة", "طهاره", "وضوء", "غسل", "تيمم", "حيض", "خلاء"},
            {"الصلاة", "صلاه"},
            {"الجماعة", "جماعه"},
            {"الجمعة", "جمعه"},
            {"العيدين", "عيدين"},
            {"الجنائز", "جنائز"},
            {"الزكاة", "زكاه"},
            {"الصدقة", "صدقه"},
            {"الصيام", "صيام"},
            {"رمضان", "رمضان"},
            {"الاعتكاف", "اعتكاف"},
            {"الحج", "حج"},
            {"العمرة", "عمره"},
            {"الطواف", "طواف"},
            {"الأضحية", "اضحيه", "ضحيه"},
            {"النكاح", "نكاح"},
            {"الطلاق", "طلاق"},
            {"العدة", "عده"},
            {"الرضاع", "رضاع"},
            {"البيوع", "بيوع", "بيع"},
            {"الربا", "ربا"},
            {"الإجارة", "اجاره"},
            {"الوقف", "وقف"},
            {"الوصية", "وصيه"},
            {"الفرائض", "فرائض", "ميراث"},
            {"النذور", "نذور"},
            {"الجهاد", "جهاد"},
            {"الإمامة", "امامه"},
            {"الدعاء", "دعاء"},
            {"الذكر", "ذكر"},
            {"القرآن", "قران"},
            {"التفسير", "تفسير"},
            {"العلم", "علم"},
            {"التوحيد", "توحيد"},
            {"القدر", "قدر"},
            {"التوبة", "توبه"},
            {"الرقاق", "رقاق"},
            {"الزهد", "زهد"},
            {"الفتن", "فتن"},
            {"المناقب والفضائل", "مناقب", "فضائل"},
            {"الشفاعة", "شفاعه"},
            {"الجنة", "جنه"},
            {"القيامة", "قيامه"},
            {"الملائكة", "ملائكه"},
            {"الأنبياء", "انبياء"},
            {"الرؤيا", "رؤيا", "رويا"},
            {"اللباس", "لباس"},
            {"الطعام", "طعام"},
            {"الأشربة", "اشربه", "شراب"},
            {"السلام", "سلام"},
            {"الاستئذان", "استئذان"},
            {"الحدود", "حدود"},
            {"القصاص", "قصاص"},
            {"الديات", "ديات"},
            {"الشهادات", "شهادات"},
            {"القضاء", "قضاء"},
            {"العتق", "عتق"},
            {"البيعة", "بيعه"},
            {"اللقطة", "لقطه"},
            {"الهبة", "هبه"},
            {"الشفعة", "شفعه"},
            {"الوكالة", "وكاله"},
            {"المزارعة", "مزارعه", "مساقاه"},
            {"الأذان", "اذان"},
            {"الإقامة", "اقامه"},
            {"الوتر", "وتر"},
            {"السهو", "سهو"},
            {"قصر الصلاة", "قصر"},
            {"التطوع", "تطوع"},
            {"السفر", "سفر"},
            {"المريض", "مريض"},
            {"الشكر والرضا", "شكر", "رضا"},
            {"الظلم", "ظلم"},
            {"الغضب", "غضب"},
            {"الكذب", "كذب"},
            {"الغيبة", "غيبه"},
            {"الصلة", "صله"},
            {"الوفاء", "وفاء"},
            {"الأمانة", "امانه"},
            {"الجار", "جار"},
            {"الضيف", "ضيف"},
            {"السنة", "سنه"},
            {"الفقه", "فقه"},
            {"النفقة", "نفقه"},
            {"الزينة", "زينه"},
            {"السواك", "سواك"},
            {"الصبر", "صبر"},
            {"الحياء", "حياء"},
            {"الأدب", "ادب"},
    };

    private Topics() { }

    private static final char[] HARAKAT = {'\u064B', '\u064C', '\u064D', '\u064E', '\u064F',
            '\u0650', '\u0651', '\u0652', '\u0670', '\u0640'};

    private static String norm(String in) {
        if (in == null) return "";
        StringBuilder b = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char ch = in.charAt(i);
            boolean skip = false;
            for (char h : HARAKAT) if (ch == h) { skip = true; break; }
            if (skip) continue;
            if (ch == '\u0623' || ch == '\u0625' || ch == '\u0622') ch = '\u0627';
            else if (ch == '\u0649') ch = '\u064A';
            else if (ch == '\u0629') ch = '\u0647';
            b.append(ch);
        }
        return b.toString();
    }

    private static boolean arabicLetter(char c) {
        return (c >= '\u0621' && c <= '\u064A') || (c >= '\u066E' && c <= '\u06D3');
    }

    /** The root starts a word, or follows one of the prefixes Arabic glues to it. */
    private static boolean atWordStart(String text, int index) {
        if (index == 0) return true;
        char before = text.charAt(index - 1);
        if (!arabicLetter(before)) return true;
        if (before == '\u0648' || before == '\u0641' || before == '\u0628'
                || before == '\u0644' || before == '\u0643') return true;
        if (index >= 2 && text.charAt(index - 1) == '\u0644' && text.charAt(index - 2) == '\u0627') return true;
        return false;
    }

    private static boolean has(String text, String root) {
        int at = text.indexOf(root);
        while (at >= 0) {
            if (atWordStart(text, at)) return true;
            at = text.indexOf(root, at + 1);
        }
        return false;
    }

    /** Every topic that the database actually supports, biggest first. */
    public static List<Topic> all(Context ctx) {
        List<Topic> out = new ArrayList<>();
        SQLiteDatabase db = ContentDb.open(ctx);
        try {
            Cursor c = db.rawQuery(
                    "SELECT kitab_title, bab_title, COUNT(*) FROM hadiths GROUP BY coll, kitab_n, bab_n",
                    null);
            List<String> titles = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            try {
                while (c.moveToNext()) {
                    String kt = c.getString(0) == null ? "" : c.getString(0);
                    String bt = c.getString(1) == null ? "" : c.getString(1);
                    titles.add(norm(kt + " " + bt));
                    counts.add(c.getInt(2));
                }
            } finally {
                c.close();
            }
            for (String[] row : TABLE) {
                Topic t = new Topic();
                t.name = row[0];
                for (int i = 0; i < titles.size(); i++) {
                    String text = titles.get(i);
                    boolean hit = false;
                    for (int r = 1; r < row.length && !hit; r++) hit = has(text, row[r]);
                    if (hit) {
                        t.chapters++;
                        t.hadiths += counts.get(i);
                    }
                }
                if (t.chapters > 0) out.add(t);
            }
        } finally {
            db.close();
        }
        java.util.Collections.sort(out, (a, b) -> b.chapters - a.chapters);
        return out;
    }
}