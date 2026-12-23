package com.elaraby.hadith.data;

/**
 * How a reference is shown. Some references repeat, inside «وفيه:», wording that is already
 * printed large on the screen as the dhikr itself; there the citation alone is shown and
 * nothing leaves the screen. Where the excerpt adds something the dhikr does not say, the whole
 * reference stays exactly as the dataset has it. No character of the book's wording is changed:
 * this only decides where the line stops.
 */
public final class ReferenceText {

    private ReferenceText() {}

    public static String display(Adhkar.Dhikr d) {
        if (d == null || d.reference == null) return "";
        String ref = d.reference.trim();
        int at = ref.indexOf("وفيه");
        if (at <= 0) return ref;
        String head = ref.substring(0, at).trim();
        String tail = ref.substring(at);
        int colon = tail.indexOf(':');
        if (colon < 0) colon = tail.indexOf('\u00BB');
        String quoted = colon > 0 ? tail.substring(colon + 1) : tail;
        if (!sameWording(quoted, d.text)) return ref;
        while (head.endsWith("،") || head.endsWith(",") || head.endsWith(" ")) {
            head = head.substring(0, head.length() - 1).trim();
        }
        return head;
    }

    /** true when the excerpt really is the same wording as the dhikr above it */
    static boolean sameWording(String excerpt, String text) {
        String a = bare(excerpt), b = bare(text);
        if (a.length() < 20 || b.length() < 20) return false;
        return b.contains(a) || a.contains(b);
    }

    /** the words alone: no harakat, no spaces, no punctuation */
    static String bare(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x064B && ch <= 0x0652) continue;
            if (ch == 0x0670 || ch == 0x0640) continue;
            if (ch == ' ' || ch == '\u00AB' || ch == '\u00BB' || ch == '(' || ch == ')'
                    || ch == '\u060C' || ch == '.' || ch == ':' || ch == '\u00AB'
                    || ch == '\u00BB' || ch == '\n') continue;
            out.append(ch);
        }
        return out.toString();
    }
}
