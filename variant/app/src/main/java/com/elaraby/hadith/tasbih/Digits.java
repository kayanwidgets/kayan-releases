package com.elaraby.hadith.tasbih;

/** His screens carry no Latin digits. */
public final class Digits {
    private Digits() { }

    public static String ar(int n) {
        char[] d = "٠١٢٣٤٥٦٧٨٩".toCharArray();
        String s = String.valueOf(Math.abs(n));
        StringBuilder b = new StringBuilder(n < 0 ? "\u061C-" : "");
        for (int i = 0; i < s.length(); i++) b.append(d[s.charAt(i) - '0']);
        return b.toString();
    }
}
