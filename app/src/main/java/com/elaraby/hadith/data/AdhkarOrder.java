package com.elaraby.hadith.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The reader's own order for one list. Only the order is stored, never the words: the screen reads
 * the cards from the dataset and puts them in this sequence, so a stored order can never change a
 * text, a count or a takhrij.
 */
public final class AdhkarOrder {

    private AdhkarOrder() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("adhkar_order", Context.MODE_PRIVATE);
    }

    public static String key(int chapter, String filter) {
        return "c" + chapter + "_" + (filter == null ? "all" : filter);
    }

    /** the saved order applied to the cards that exist now; unknown ids are dropped, new ones kept */
    public static List<Adhkar.Dhikr> apply(Context c, int chapter, String filter,
                                           List<Adhkar.Dhikr> base) {
        String s = prefs(c).getString(key(chapter, filter), null);
        if (s == null || s.trim().isEmpty()) return base;
        Map<String, Adhkar.Dhikr> left = new LinkedHashMap<>();
        for (Adhkar.Dhikr d : base) left.put(d.id, d);
        List<Adhkar.Dhikr> out = new ArrayList<>();
        for (String id : s.split(",")) {
            Adhkar.Dhikr d = left.remove(id.trim());
            if (d != null) out.add(d);
        }
        out.addAll(left.values());
        return out;
    }

    public static void save(Context c, int chapter, String filter, List<Adhkar.Dhikr> list) {
        StringBuilder b = new StringBuilder();
        for (Adhkar.Dhikr d : list) {
            if (b.length() > 0) b.append(',');
            b.append(d.id);
        }
        prefs(c).edit().putString(key(chapter, filter), b.toString()).apply();
    }

    public static void reset(Context c, int chapter, String filter) {
        prefs(c).edit().remove(key(chapter, filter)).apply();
    }

    public static boolean isCustom(Context c, int chapter, String filter) {
        String s = prefs(c).getString(key(chapter, filter), null);
        return s != null && !s.trim().isEmpty();
    }
}
