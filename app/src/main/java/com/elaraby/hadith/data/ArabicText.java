package com.elaraby.hadith.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Query normalisation. It must match, character for character, the rule used to
 * build text_plain in the shipped database, or searches miss:
 *   drop harakat and tatweel, unify alef/hamza and ya and ta-marbuta,
 *   keep Arabic letters and spaces only, collapse whitespace.
 */
public final class ArabicText {

    private ArabicText() {}

    public static final class Normalized {
        public final String text;
        /** index in the original string for each char of {@link #text} */
        public final int[] origin;
        Normalized(String text, int[] origin) { this.text = text; this.origin = origin; }
    }

    public static boolean isDiacritic(char c) {
        return (c >= 0x064B && c <= 0x0652) || c == 0x0670 || c == 0x0640;
    }

    public static char unify(char c) {
        switch (c) {
            case 0x0622: case 0x0623: case 0x0625: case 0x0671: return 0x0627;
            case 0x0649: return 0x064A;
            case 0x0629: return 0x0647;
            default: return c;
        }
    }

    private static boolean keep(char c) {
        return c >= 0x0621 && c <= 0x064A;
    }

    public static String normalize(String in) {
        return normalizeWithMap(in).text;
    }

    /** Same rule as {@link #normalize}, keeping a map back to the original text. */
    public static Normalized normalizeWithMap(String in) {
        if (in == null) in = "";
        StringBuilder sb = new StringBuilder(in.length());
        int[] map = new int[in.length() + 1];
        boolean pendingSpace = false;
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            if (isDiacritic(c)) continue;
            char u = unify(c);
            if (keep(u)) {
                if (pendingSpace && sb.length() > 0) {
                    map[sb.length()] = i;
                    sb.append(' ');
                }
                pendingSpace = false;
                map[sb.length()] = i;
                sb.append(u);
            } else {
                pendingSpace = true;
            }
        }
        int[] origin = new int[sb.length()];
        System.arraycopy(map, 0, origin, 0, sb.length());
        return new Normalized(sb.toString(), origin);
    }

    public static List<String> tokens(String in) {
        List<String> out = new ArrayList<>();
        String n = normalize(in).trim();
        if (n.isEmpty()) return out;
        for (String t : n.split(" ")) if (!t.isEmpty()) out.add(t);
        return out;
    }

    public static boolean isNumericQuery(String q) {
        if (q == null) return false;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < q.length(); i++) {
            char c = q.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c >= 0x0660 && c <= 0x0669) sb.append((char) ('0' + (c - 0x0660)));
            else if (c >= 0x06F0 && c <= 0x06F9) sb.append((char) ('0' + (c - 0x06F0)));
            else if (!Character.isWhitespace(c)) return false;
        }
        return sb.length() > 0;
    }

    public static int numericValue(String q) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < q.length(); i++) {
            char c = q.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c >= 0x0660 && c <= 0x0669) sb.append((char) ('0' + (c - 0x0660)));
            else if (c >= 0x06F0 && c <= 0x06F9) sb.append((char) ('0' + (c - 0x06F0)));
        }
        try { return Integer.parseInt(sb.toString()); } catch (Exception e) { return -1; }
    }

    /**
     * Arabic counts the way Arabic counts: one has no numeral, two is a dual, three to ten take
     * the plural, eleven and above take the singular accusative.
     */
    public static String count(int n, String one, String two, String few, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        int m = n % 100;
        if (m >= 3 && m <= 10) return com.elaraby.hadith.tasbih.Digits.ar(n) + " " + few;
        return com.elaraby.hadith.tasbih.Digits.ar(n) + " " + many;
    }

    public static String babs(int n) {
        return count(n, "باب واحد", "بابان", "أبواب", "بابًا");
    }

    public static String adhkar(int n) {
        return count(n, "ذكر واحد", "ذكران", "أذكار", "ذكرًا");
    }

    /**
     * The reference strings' encoding artefact: the HTML export pushed spaces in between a
     * letter and its own haraka. This drops a space only when the character on one side of it
     * is a combining mark, which is the narrowest rule that cannot touch a real word gap.
     */
    public static String repairSpacing(String in) {
        if (in == null || in.isEmpty()) return in;
        String s = in.replace("\u0640", "");
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == ' ') {
                char prev = i > 0 ? s.charAt(i - 1) : 0;
                char next = i + 1 < s.length() ? s.charAt(i + 1) : 0;
                boolean prevMark = prev >= 0x064B && prev <= 0x0652;
                boolean nextMark = next >= 0x064B && next <= 0x0652;
                if (prevMark || nextMark) continue;
            }
            out.append(ch);
        }
        return out.toString();
    }
}
