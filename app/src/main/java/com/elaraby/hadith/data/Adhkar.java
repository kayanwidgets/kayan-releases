package com.elaraby.hadith.data;

import android.content.Context;
import android.content.SharedPreferences;


import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * أذكار حصن المسلم, exactly as the dataset has them: 132 بابًا and 293 records, with the
 * author's own reference, the al-Albani grading where the dataset carries one, and the
 * count where the book states one. Nothing here is written by hand: the asset is the
 * dataset file, and every field shown on screen comes out of it.
 */
public final class Adhkar {

    /** The dataset file, byte for byte. */
    public static final String ASSET = "adhkar.json";

    /** Themes are a way of reaching a باب, not a claim about the book: the book has no groups. */
    public static final String T_SABAH = "الصباح والمساء";
    public static final String T_SLEEP = "النوم";
    public static final String T_PRAYER = "الصلاة";
    public static final String T_FOOD = "الطعام";
    public static final String T_TRAVEL = "السفر";
    public static final String T_ILL = "المرض والموت";
    public static final String T_OCCASION = "المناسبات";
    public static final String T_DUA = "الأدعية والذكر";
    public static final String[] THEMES = {T_SABAH, T_SLEEP, T_PRAYER, T_FOOD, T_TRAVEL,
            T_ILL, T_OCCASION, T_DUA};

    private static final int[] C_SLEEP = {1, 28, 29, 30, 31};
    private static final int[] C_PRAYER = {8, 9, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23,
            24, 25, 26, 32, 33};
    private static final int[] C_SABAH = {27};
    private static final int[] C_FOOD = {68, 69, 70, 71, 72, 73, 74, 75, 76};
    private static final int[] C_TRAVEL = {95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105};
    private static final int[] C_ILL = {48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 124};
    private static final int[] C_OCCASION = {2, 3, 4, 5, 6, 7, 10, 11, 47, 77, 78, 79, 80, 81, 84,
            85, 86, 87, 88, 89, 90, 91, 92, 93, 94, 108, 109, 110, 115, 116, 117, 118, 119, 120,
            121, 122, 123};
    private static final int[] C_DUA = {34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 61,
            62, 63, 64, 65, 66, 67, 82, 83, 106, 107, 111, 112, 113, 114, 125, 126, 127, 128,
            129, 130, 131, 132};

    private Adhkar() {}

    // ---------------------------------------------------------------- model

    /**
     * The book prints «ثلاث مرات» once, after the three Quls, because they are read together
     * three times: الإخلاص, الفلق and الناس each carry a target of three, and آية الكرسي stays
     * one. Settled with the owner; do not reopen it as a question.
     */
    private static final Map<String, Integer> READ_TOGETHER = new LinkedHashMap<>();
    static {
        // The three Quls are dhikr-078/079/080 and their own records already carry «3», so the
        // numbers are read from the data and nothing is forced here. This block used to force 3 on
        // 089/090/091, which was wrong: 089 is «اللهم عالم الغيب والشهادة», said once.
    }

    /**
     * One reference in the dataset is a stray fragment: سيد الاستغفار carries «( أقر وأعترف. )».
     * The record's words match Sahih al-Bukhari 6306, كتاب الدعوات, باب أفضل الاستغفار, checked on
     * https://sunnah.com/bukhari:6306, so that is the citation the screen shows. Nothing is
     * invented: if the wording had not matched that page, the record would show no reference.
     */
    private static final Map<String, String> REFERENCE_FIX = new LinkedHashMap<>();
    static {
        REFERENCE_FIX.put("dhikr-094", "رواه البخاري (٦٣٠٦)");
    }

    public static final class Dhikr {
        public final String id;
        public final int chapter;
        public final String type;        // dhikr | instruction | closing
        public final String text;
        public final String countText;   // the book's own wording, as printed
        public final int target;         // 0 when the book gives no single count
        public final String reference;
        public final String grade;       // null unless the dataset carries a grading
        public final String gradeBasis;  // albani_sahih_reference | albani_ruling_cited
        public final String note;
        /** asset path of this card's own recitation, or null when there is none */
        public final String audio;
        /** تسجيل صيغة المساء حين تختلف عن الصباح، وإلا null */
        public final String eveningAudio;
        /** the print ties this card to the morning list, the evening list, or both */
        public final boolean morning;
        public final boolean evening;
        /** صيغة المساء المطبوعة كما هي («وإذا أمسى قال: …») لسجل صيغته تختلف عن الصباح */
        public final String eveningText;

        Dhikr(Map<String, Object> o) {
            id = str(o, "id");
            chapter = num(o, "chapter");
            String t = str(o, "type");
            type = t == null ? "dhikr" : t;
            String x = str(o, "text");
            text = x == null ? "" : x;
            // the export stores some counts as a number («3» for the three Quls) and some as the
            // printed words; a numeric one used to be dropped by str() and the card fell to one
            Object rawCount = o.get("count");
            String c = rawCount == null ? null
                    : rawCount instanceof String ? (String) rawCount
                    : rawCount instanceof Double ? String.valueOf(((Double) rawCount).intValue())
                    : String.valueOf(rawCount);
            if (c == null || c.trim().isEmpty()) c = buriedCount(text);
            countText = c;
            int tgt = parseTarget(countText);
            // The book says a dhikr with no printed repetition once, so the target is one.
            // Only an instruction or a closing line has no counter at all.
            if (tgt == 0 && !isInstruction()) tgt = 1;
            Integer stated = READ_TOGETHER.get(id);
            if (stated != null) tgt = stated;
            target = tgt;
            String ref = str(o, "reference");
            String fixedRef = REFERENCE_FIX.get(id);
            reference = fixedRef != null ? fixedRef : ref;
            Object g = o.get("grading");
            Map<String, Object> gm = g instanceof Map ? (Map<String, Object>) g : null;
            grade = gm == null ? null : str(gm, "grade");
            gradeBasis = gm == null ? null : str(gm, "basis");
            note = str(o, "note");
            audio = str(o, "audio");
            eveningAudio = str(o, "evening_audio");
            morning = bool(o, "morning");
            evening = bool(o, "evening");
            eveningText = str(o, "evening_text");
        }

        private static boolean bool(Map<String, Object> o, String k) {
            Object v = o.get(k);
            return v instanceof Boolean && (Boolean) v;
        }

        private static String str(Map<String, Object> o, String k) {
            Object v = o.get(k);
            return v instanceof String ? (String) v : null;
        }

        private static int num(Map<String, Object> o, String k) {
            Object v = o.get(k);
            return v instanceof Double ? ((Double) v).intValue() : 0;
        }

        /**
         * A few records carry the book's count inside the text instead of the count field:
         * a trailing parenthesis («(يفعلُ ذلك ثلاث مرات)») or a bracketed note («[ثلاثاً]»).
         * Read it from there rather than leaving a real count off the screen.
         */
        private static String buriedCount(String text) {
            if (text == null) return null;
            // أول قوس فيه عدد هو العدد. آخر قوس كان بياخد البديل («أو مرة واحدة عند الكسل»)
            // فيقرأ العدد واحدًا في مواضع عدّها عشرة.
            int from = 0;
            while (true) {
                int open = text.indexOf('(', from);
                if (open < 0) break;
                int close = text.indexOf(')', open + 1);
                if (close < 0) break;
                if (isRepetition(text.substring(open + 1, close)))
                    return text.substring(open + 1, close);
                from = close + 1;
            }
            // A bracketed bare numeral («[ثلاثاً]») repeats one clause, not the whole record, so it
            // is not the record's count. A bracketed «مرات» phrase is the record's own count.
            int br = text.indexOf(']');
            if (br > 0) {
                int bo = text.lastIndexOf('[', br);
                if (bo >= 0 && isRepetition(text.substring(bo + 1, br)))
                    return text.substring(bo + 1, br);
            }
            return null;
        }

        private static boolean isRepetition(String s) {
            String n = norm(s);
            return n.contains("مره") || n.contains("مرات") || n.contains("مرتين");
        }

        /** An instruction or a closing line is not a dhikr: no counter, no «تم». */
        public boolean isInstruction() {
            return "instruction".equals(type) || "closing".equals(type);
        }

        /**
         * العدد كما يُعرض على الشاشة: رقم مجرّد يتحوّل لكلام عربي زي المطبوع
         * («٣» ← «ثلاثَ مرَّاتٍ»)، وأي صيغة مطبوعة بتفضل كما هي. مفيش لاتيني على شاشة عربية.
         */
        public String countLabel() {
            if (countText == null) return "";
            String t = countText.trim();
            StringBuilder b = new StringBuilder(t.length());
            boolean digits = t.length() > 0;
            for (int i = 0; i < t.length(); i++) {
                char ch = t.charAt(i);
                if (ch >= '0' && ch <= '9') { b.append((char) ('\u0660' + (ch - '0'))); continue; }
                if (ch >= '\u0660' && ch <= '\u0669') { b.append(ch); continue; }
                digits = false;
                b.append(ch);
            }
            if (digits) {
                String words = COUNT_WORDS.get(t);
                if (words != null) return words;
            }
            return b.toString();
        }

        /** صيغة العدد المطبوعة للعدادات الرقمية القليلة (الثلاثة قلاقل ونحوها) */
        private static final java.util.Map<String, String> COUNT_WORDS =
                new java.util.LinkedHashMap<String, String>();
        static {
            COUNT_WORDS.put("1", "مرَّةً واحدةً");
            COUNT_WORDS.put("2", "مرَّتين");
            COUNT_WORDS.put("3", "ثلاثَ مرَّاتٍ");
            COUNT_WORDS.put("4", "أربعَ مرَّاتٍ");
            COUNT_WORDS.put("5", "خمسَ مرَّاتٍ");
            COUNT_WORDS.put("6", "ستَّ مرَّاتٍ");
            COUNT_WORDS.put("7", "سبعَ مرَّاتٍ");
            COUNT_WORDS.put("8", "ثمانيَ مرَّاتٍ");
            COUNT_WORDS.put("9", "تسعَ مرَّاتٍ");
            COUNT_WORDS.put("10", "عشرَ مرَّاتٍ");
        }

        /** نص الذكر في القائمة المطلوبة: صيغة المساء المطبوعة إن وجدت، وإلا النص نفسه */
        public String textFor(String filter) {
            if ("evening".equals(filter) && eveningText != null && !eveningText.trim().isEmpty())
                return eveningText;
            return text;
        }

        /**
         * التسجيلات في المصدر مسجّلة بصيغة الصباح وحدها. فحين تختلف صيغة المساء عن الصباح
         * لا يوجد تسجيل يطابقها، ولا يجوز تشغيل تسجيل الصباح مكانها.
         */
        public boolean hasAudioFor(String filter) {
            return audioFor(filter) != null;
        }

        /** التسجيل المطابق للقائمة: تسجيل المساء إن وُجد، وإلا التسجيل الواحد */
        public String audioFor(String filter) {
            if ("evening".equals(filter)) {
                if (eveningAudio != null && !eveningAudio.trim().isEmpty()) return eveningAudio;
                // صيغة مساء مختلفة بلا تسجيل مساء: لا يُشغَّل تسجيل الصباح مكانها
                if (eveningText != null && !eveningText.trim().isEmpty()) return null;
            }
            return audio;
        }
    }

    public static final class Chapter {
        public final int num;
        public final String title;
        public final List<Dhikr> items = new ArrayList<>();

        Chapter(int num, String title) {
            this.num = num;
            this.title = title;
        }

        /** the cards the print puts in one of the two lists; null filter means the whole chapter */
        public List<Dhikr> items(String filter) {
            if (filter == null) return items;
            List<Dhikr> out = new ArrayList<>();
            for (Dhikr d : items) {
                if ("morning".equals(filter) ? d.morning : d.evening) out.add(d);
            }
            return out;
        }

        public int dhikrCount() {
            int n = 0;
            for (Dhikr d : items) if (!d.isInstruction()) n++;
            return n;
        }
    }

    private static final boolean DEBUG = true;
    private static List<Chapter> chapters;
    private static final Map<String, Dhikr> byId = new LinkedHashMap<>();

    public static synchronized void load(Context c) {
        if (chapters != null) return;
        try {
            loadJson(read(c));
        } catch (Exception e) {
            chapters = new ArrayList<>();
        }
    }

    /** same parse, from the bytes themselves: the render test feeds it the asset file */
    @SuppressWarnings("unchecked")
    public static synchronized void loadJson(String json) {
        List<Chapter> out = new ArrayList<>();
        Map<Integer, Chapter> index = new LinkedHashMap<>();
        try {
            Object root = Json.parse(json);
            if (root instanceof Map) {
                Map<String, Object> m = (Map<String, Object>) root;
                Object chs = m.get("chapters");
                if (chs instanceof List) {
                    for (Object o : (List<Object>) chs) {
                        Map<String, Object> c = (Map<String, Object>) o;
                        int n = c.get("num") instanceof Double ? ((Double) c.get("num")).intValue() : 0;
                        Object title = c.get("title");
                        Chapter ch = new Chapter(n, title instanceof String ? (String) title : "");
                        out.add(ch);
                        index.put(ch.num, ch);
                    }
                }
                Object items = m.get("adhkar");
                if (items instanceof List) {
                    for (Object o : (List<Object>) items) {
                        Dhikr d = new Dhikr((Map<String, Object>) o);
                        byId.put(d.id, d);
                        Chapter ch = index.get(d.chapter);
                        if (ch != null) ch.items.add(d);
                    }
                }
            }
        } catch (Exception e) {
            if (DEBUG) e.printStackTrace();
            out.clear();
            byId.clear();
        }
        chapters = out;
    }

    private static String read(Context c) throws Exception {
        InputStream in = c.getAssets().open(ASSET);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    public static boolean ready() { return chapters != null && !chapters.isEmpty(); }

    public static List<Chapter> chapters() {
        return chapters == null ? new ArrayList<Chapter>() : chapters;
    }

    public static Chapter chapter(int num) {
        if (chapters == null) return null;
        for (Chapter ch : chapters) if (ch.num == num) return ch;
        return null;
    }

    public static Dhikr byId(String id) { return byId.get(id); }

    public static int chapterCount() { return chapters == null ? 0 : chapters.size(); }

    public static int recordCount() { return byId.size(); }

    /** records that are dhikr text, not an instruction or a closing line */
    public static int dhikrCount() {
        int n = 0;
        for (Dhikr d : byId.values()) if (!d.isInstruction()) n++;
        return n;
    }

    public static String themeOf(int chapter) {
        if (contains(C_SABAH, chapter)) return T_SABAH;
        if (contains(C_SLEEP, chapter)) return T_SLEEP;
        if (contains(C_PRAYER, chapter)) return T_PRAYER;
        if (contains(C_FOOD, chapter)) return T_FOOD;
        if (contains(C_TRAVEL, chapter)) return T_TRAVEL;
        if (contains(C_ILL, chapter)) return T_ILL;
        if (contains(C_OCCASION, chapter)) return T_OCCASION;
        if (contains(C_DUA, chapter)) return T_DUA;
        return null;   // reaches the list under «الكل» only
    }

    private static boolean contains(int[] a, int v) {
        for (int x : a) if (x == v) return true;
        return false;
    }

    /**
     * The book's count as a number, and only when it names one count. «عشر مرات، أو مرة واحدة
     * عند الكسل» names two, so it gets no target and the card stays a plain tap-through:
     * inventing a target would be inventing a ruling.
     */
    public static int parseTarget(String countText) {
        if (countText == null) return 0;
        // The stored count is sometimes a plain digit («3») and sometimes the print's own
        // parenthetical («(مائةَ مرَّةٍ إذا أصبحَ)»). A digit is the count and needs no words.
        java.util.regex.Matcher digits =
                java.util.regex.Pattern.compile("[0-9\\u0660-\\u0669]+").matcher(countText);
        if (digits.find()) {
            String d = digits.group();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < d.length(); i++) {
                char ch = d.charAt(i);
                b.append(ch >= '\u0660' && ch <= '\u0669' ? (char) ('0' + (ch - '\u0660')) : ch);
            }
            try {
                return Integer.parseInt(b.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        String[] toks = norm(countText).split("[^\\p{L}]+");
        // The export sometimes splits a numeral with a space («ثَ لاثَ»); rejoin it.
        for (int i = 0; i < toks.length - 1; i++) {
            if ("ث".equals(toks[i]) && toks[i + 1].startsWith("لاث")) {
                toks[i] = "ثلاث";
                toks[i + 1] = toks[i + 1].length() > 4 ? toks[i + 1].substring(4) : "";
            }
        }
        for (String t : toks) if ("او".equals(t)) return 0;   // two counts offered: no target
        int unit = 0, tens = 0, hundred = 0, thousand = 0;
        for (String tok : toks) {
            if (tok.isEmpty()) continue;
            String k = norm(tok);
            if (!WORDS.containsKey(k) && k.startsWith("و") && k.length() > 1) k = k.substring(1);
            Integer v = WORDS.get(k);
            if (v == null) continue;
            int kind = KIND.get(k);
            if (kind == 1) unit = Math.max(unit, v);
            else if (kind == 2) tens = Math.max(tens, v);
            else if (kind == 3) hundred = Math.max(hundred, v);
            else thousand = Math.max(thousand, v);
        }
        return thousand * 1000 + hundred + tens + unit;
    }

    /** 1 unit, 2 tens, 3 hundreds, 4 thousands */
    private static final Map<String, Integer> WORDS = new LinkedHashMap<>();
    private static final Map<String, Integer> KIND = new LinkedHashMap<>();

    private static void w(int kind, int value, String... words) {
        for (String s : words) {
            String k = norm(s);
            WORDS.put(k, value);
            KIND.put(k, kind);
        }
    }

    static {
        // «مرة» is the noun the count hangs on («مائة مرة» is 100, not 101), so it is not a number
        w(1, 1, "واحدة", "أحد", "إحدى");
        w(1, 2, "مرتين", "مرتان", "اثنتين", "اثنتان", "اثنين");
        w(1, 3, "ثلاث", "ثلاثا", "ثلاثة");
        w(1, 4, "أربع", "أربعا", "أربعة");
        w(1, 5, "خمس", "خمسا", "خمسة");
        w(1, 6, "ست", "ستا", "ستة");
        w(1, 7, "سبع", "سبعا", "سبعة");
        w(1, 8, "ثمان", "ثماني", "ثمانيا", "ثمانية");
        w(1, 9, "تسع", "تسعا", "تسعة");
        w(1, 10, "عشر", "عشرة", "عشرا");

        w(2, 20, "عشرون");
        w(2, 30, "ثلاثين");
        w(2, 40, "أربعين");
        w(2, 50, "خمسين");
        w(2, 60, "ستين");
        w(2, 70, "سبعين");
        w(2, 80, "ثمانين");
        w(2, 90, "تسعين");

        w(3, 100, "مائة", "مئة");
        w(3, 200, "مائتين");
        w(4, 1000, "ألف");
    }

    private static String norm(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x064B && ch <= 0x0652) continue;   // harakat
            if (ch == 0x0670 || ch == 0x0640) continue;   // dagger alef, tatweel
            if (ch == '(' || ch == ')' || ch == '[' || ch == ']' || ch == '،') {
                b.append(' ');
                continue;
            }
            if (ch == 'أ' || ch == 'إ' || ch == 'آ') { b.append('ا'); continue; }
            b.append(ch);
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    // ------------------------------------------------------------- progress

    /** Today's progress, per dhikr. Rolls over at midnight: a new day starts at zero. */
    public static final class Progress {
        private static final String PREFS = "adhkar_progress";

        private Progress() {}

        private static SharedPreferences p(Context c) {
            return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        }

        private static String today() {
            Calendar k = Calendar.getInstance();
            return k.get(Calendar.YEAR) + "-" + (k.get(Calendar.MONTH) + 1) + "-"
                    + k.get(Calendar.DAY_OF_MONTH);
        }

        /** forgets yesterday without needing a background job */
        private static SharedPreferences.Editor fresh(Context c) {
            SharedPreferences sp = p(c);
            SharedPreferences.Editor e = sp.edit();
            if (!today().equals(sp.getString("day", ""))) {
                e.clear();
                e.putString("day", today());
            }
            return e;
        }

        /**
         * A counter belongs to one list, not to a record: the same dhikr appears in أذكار الصباح
         * and أذكار المساء, and sharing one key made the evening open already finished.
         */
        private static String k(String scope, String id) {
            return "t_" + scope + "_" + id;
        }

        public static int taps(Context c, String scope, String id) {
            if (!today().equals(p(c).getString("day", ""))) return 0;
            return p(c).getInt(k(scope, id), 0);
        }

        public static boolean done(Context c, String scope, Dhikr d) {
            if (d.target > 0) return taps(c, scope, d.id) >= d.target;
            return doneSet(c, scope).contains(d.id);
        }

        private static Set<String> doneSet(Context c, String scope) {
            SharedPreferences sp = p(c);
            if (!today().equals(sp.getString("day", ""))) return new HashSet<>();
            Set<String> s = sp.getStringSet("done_" + scope, null);
            return s == null ? new HashSet<String>() : new HashSet<>(s);
        }

        /** one tap: counts up to the target, or marks a plain dhikr done */
        public static void tap(Context c, String scope, Dhikr d) {
            if (d.target > 0) {
                int n = Math.min(d.target, taps(c, scope, d.id) + 1);
                fresh(c).putInt(k(scope, d.id), n).apply();
            } else {
                Set<String> s = doneSet(c, scope);
                if (!s.add(d.id)) s.remove(d.id);
                fresh(c).putStringSet("done_" + scope, s).apply();
            }
        }

        public static void setDone(Context c, String scope, Dhikr d, boolean on) {
            if (d.target > 0) {
                fresh(c).putInt(k(scope, d.id), on ? d.target : 0).apply();
            } else {
                Set<String> s = doneSet(c, scope);
                if (on) s.add(d.id); else s.remove(d.id);
                fresh(c).putStringSet("done_" + scope, s).apply();
            }
        }

        /** a long press zeroes this record in this list only */
        public static void reset(Context c, String scope, Dhikr d) {
            if (d.target > 0) {
                fresh(c).remove(k(scope, d.id)).apply();
            } else {
                Set<String> s = doneSet(c, scope);
                s.remove(d.id);
                fresh(c).putStringSet("done_" + scope, s).apply();
            }
        }

        /** the small «تصفير» button on a chapter clears every counter in that list */
        public static void resetScope(Context c, String scope, List<Dhikr> items) {
            SharedPreferences.Editor e = fresh(c);
            for (Dhikr d : items) {
                e.remove(k(scope, d.id));
            }
            e.remove("done_" + scope);
            e.apply();
        }

        /** the adhkar chapter on its own, for callers that are not looking at a filtered list */
        public static int taps(Context c, String id) { return taps(c, "ch27", id); }
        public static boolean done(Context c, Dhikr d) { return done(c, "ch27", d); }
        public static void tap(Context c, Dhikr d) { tap(c, "ch27", d); }
        public static void setDone(Context c, Dhikr d, boolean on) { setDone(c, "ch27", d, on); }
        public static void reset(Context c, Dhikr d) { reset(c, "ch27", d); }

        public static int doneIn(Context c, String scope, Chapter ch) {
            int n = 0;
            for (Dhikr d : ch.items) if (!d.isInstruction() && done(c, scope, d)) n++;
            return n;
        }

        /** every list's finished records today, each list counted on its own */
        public static int doneToday(Context c, String scope) {
            int n = 0;
            for (Dhikr d : byId.values()) if (!d.isInstruction() && done(c, scope, d)) n++;
            return n;
        }
    }

    /**
     * A small JSON reader, so the same parse runs on the phone and in the render harness:
     * the harness only has Android's stubs for org.json, and a parse that cannot be tested
     * is a parse that has not been checked. Objects, arrays, strings, numbers, true/false/null.
     */
    static final class Json {
        private final String s;
        private int i;

        private Json(String s) { this.s = s; }

        static Object parse(String text) {
            Json j = new Json(text);
            j.ws();
            return j.value();
        }

        private void ws() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == 0xFEFF) i++;
                else break;
            }
        }

        private Object value() {
            ws();
            if (i >= s.length()) return null;
            char c = s.charAt(i);
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            if (s.startsWith("null", i)) { i += 4; return null; }
            return number();
        }

        private Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            ws();
            if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
            while (i < s.length()) {
                ws();
                String k = string();
                ws();
                if (i < s.length() && s.charAt(i) == ':') i++;
                m.put(k, value());
                ws();
                if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
                if (i < s.length() && s.charAt(i) == '}') { i++; break; }
                break;
            }
            return m;
        }

        private List<Object> array() {
            List<Object> a = new ArrayList<>();
            i++;
            ws();
            if (i < s.length() && s.charAt(i) == ']') { i++; return a; }
            while (i < s.length()) {
                a.add(value());
                ws();
                if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
                if (i < s.length() && s.charAt(i) == ']') { i++; break; }
                break;
            }
            return a;
        }

        private String string() {
            StringBuilder b = new StringBuilder();
            if (i < s.length() && s.charAt(i) == '"') i++;
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') break;
                if (c != '\\') { b.append(c); continue; }
                if (i >= s.length()) break;
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': b.append('\n'); break;
                    case 't': b.append('\t'); break;
                    case 'r': b.append('\r'); break;
                    case 'b': b.append('\b'); break;
                    case 'f': b.append('\f'); break;
                    case 'u':
                        if (i + 4 <= s.length()) {
                            b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4;
                        }
                        break;
                    default: b.append(e);
                }
            }
            return b.toString();
        }

        private Double number() {
            int start = i;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E'
                        || (c >= '0' && c <= '9')) i++;
                else break;
            }
            if (start == i) { i++; return 0d; }
            return Double.valueOf(s.substring(start, i));
        }
    }
}
