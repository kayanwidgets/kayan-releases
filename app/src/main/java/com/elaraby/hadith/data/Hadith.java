package com.elaraby.hadith.data;

import java.util.ArrayList;
import java.util.List;

/** One record exactly as the source holds it. Nothing is merged or rewritten. */
public final class Hadith {
    public String id = "";          // "bukhari:1", "muslim:u8"
    public String coll = "";        // "bukhari" | "muslim"
    public Integer number;          // first printed number in the edition's own order
    public String abdBaqi = "";     // Muslim: the Abd al-Baqi number readers cite
    public int kitabN;
    public String kitabTitle = "";
    public int babN;
    public String babTitle = "";
    public String text = "";
    public String textPlain = "";
    public String matn = "";      // the matn alone, without the chain
    public String matnSrc = "";   // the edition the vowelized matn follows, empty if none
    public String matnRef = "";   // its page or hadith number in that edition
    public String matnVowelized = ""; // the vowelized matn from that edition, shown as its own block
    public boolean matnBlock;     // true when the body is not vowelized but a vowelized matn exists
    public List<String> narrators = new ArrayList<>();
    public boolean favourite;

    /** The number a reader would quote for this hadith. */
    public String citation() {
        if ("muslim".equals(coll) && abdBaqi != null && !abdBaqi.isEmpty()) return abdBaqi;
        return number == null ? "" : String.valueOf(number);
    }

    /** The صحابي: last link of the chain. */
    public String companion() {
        for (int i = narrators.size() - 1; i >= 0; i--) {
            String n = narrators.get(i);
            if (n != null && !n.trim().isEmpty()) return n.trim();
        }
        return "";
    }

    public String chain() {
        StringBuilder sb = new StringBuilder();
        for (String n : narrators) {
            if (n == null || n.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ← ");
            sb.append(n.trim());
        }
        return sb.toString();
    }

    public static String cleanTitle(String t) {
        if (t == null) return "";
        String s = t.trim();
        while (s.endsWith(".") || s.endsWith("،")) s = s.substring(0, s.length() - 1).trim();
        return s;
    }
}
