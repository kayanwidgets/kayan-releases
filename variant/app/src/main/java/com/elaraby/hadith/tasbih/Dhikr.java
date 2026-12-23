package com.elaraby.hadith.tasbih;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * One dhikr line: the exact vocalised wording, the hadith it comes from with its
 * number, the group it belongs to, and a default target.
 * Only entries verified word-for-word in the shipped database are listed here.
 */
public final class Dhikr {

    public static final String CUSTOM_GROUP = "أذكاري";

    public final String text;
    public final String source;
    public final String group;
    public final int target;

    public Dhikr(String text, String source, String group, int target) {
        this.text = text == null ? "" : text;
        this.source = source == null ? "" : source;
        this.group = group == null ? "" : group;
        this.target = Math.max(1, target);
    }

    public static final List<Dhikr> DEFAULTS = new ArrayList<>();

    static {
        DEFAULTS.add(new Dhikr("سبحان الله وبحمده", "صحيح البخاري · رقم الحديث ٦٤٠٥", "التسبيح", 100));
        DEFAULTS.add(new Dhikr("سبحان الله العظيم، سبحان الله وبحمده", "صحيح البخاري · رقم الحديث ٦٤٠٦", "التسبيح", 33));
        DEFAULTS.add(new Dhikr("سبحان الله وبحمده سبحان الله العظيم", "صحيح البخاري · رقم الحديث ٦٦٨٢", "التسبيح", 33));
        DEFAULTS.add(new Dhikr("لا إله إلا الله وحده لا شريك له له الملك وله الحمد وهو على كل شيء قدير", "صحيح البخاري · رقم الحديث ٣٢٩٣", "التهليل", 100));
        DEFAULTS.add(new Dhikr("أستغفر الله", "صحيح البخاري · رقم الحديث ٦٣٠٧", "الاستغفار", 100));
        DEFAULTS.add(new Dhikr("اللهم صل على محمد وعلى آل محمد كما صليت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد اللهم بارك على محمد وعلى آل محمد كما باركت على إبراهيم وعلى آل إبراهيم إنك حميد مجيد", "صحيح البخاري · رقم الحديث ٣٣٧٠", "الصلاة على النبي", 10));
        DEFAULTS.add(new Dhikr("حسبي الله ونعم الوكيل", "صحيح البخاري · رقم الحديث ٤٥٦٤", "أدعية", 33));
        DEFAULTS.add(new Dhikr("لا حول ولا قوة إلا بالله", "صحيح البخاري · رقم الحديث ١١٥٤", "أدعية", 33));
        DEFAULTS.add(new Dhikr("سبحان الله وبحمده، سبحان الله العظيم", "صحيح مسلم · رقم الحديث ٢٦٩٤", "التسبيح", 33));
        DEFAULTS.add(new Dhikr("الحمد لله", "صحيح مسلم · رقم الحديث ٢٢٣", "التحميد", 33));
        DEFAULTS.add(new Dhikr("لا إله إلا الله وحده لا شريك له له الملك، وله الحمد وهو على كل شيء قدير", "صحيح مسلم · رقم الحديث ٢٦٩٣", "التهليل", 10));
        DEFAULTS.add(new Dhikr("اللهم إني أسألك العافية", "صحيح مسلم · رقم الحديث ٢٧١٢", "أدعية", 33));
        DEFAULTS.add(new Dhikr("سبحان الله وبحمده، عدد خلقه، ورضا نفسه، وزنة عرشه، ومداد كلماته", "صحيح مسلم · رقم الحديث ٢٧٢٦", "التسبيح", 33));
    }

    /** Section order on the list screen. */
    private static final String[] GROUP_ORDER = {
            "التسبيح", "التحميد", "التهليل", "الاستغفار", "الصلاة على النبي", "أدعية", CUSTOM_GROUP};

    private static int groupRank(String g) {
        for (int i = 0; i < GROUP_ORDER.length; i++) if (GROUP_ORDER[i].equals(g)) return i;
        return GROUP_ORDER.length;
    }

    public static List<Dhikr> all(String customJson) {
        List<Dhikr> out = new ArrayList<>(DEFAULTS);
        if (customJson != null && !customJson.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(customJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String t = o.optString("text", "").trim();
                    if (!t.isEmpty()) out.add(new Dhikr(t, "", CUSTOM_GROUP, o.optInt("target", 33)));
                }
            } catch (Exception ignored) {
            }
        }
        java.util.Collections.sort(out, (a, b) -> groupRank(a.group) - groupRank(b.group));
        return out;
    }

    public static String addCustom(String customJson, String text) {
        try {
            JSONArray arr = customJson == null || customJson.isEmpty() ? new JSONArray() : new JSONArray(customJson);
            JSONObject o = new JSONObject();
            o.put("text", text.trim());
            o.put("target", 33);
            arr.put(o);
            return arr.toString();
        } catch (Exception e) {
            return customJson;
        }
    }
}
