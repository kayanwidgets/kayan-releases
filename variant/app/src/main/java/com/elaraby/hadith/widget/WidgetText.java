package com.elaraby.hadith.widget;

import java.util.HashMap;
import java.util.Map;

/**
 * The launcher draws the widget's text with a font we do not control, so every
 * character the hadith corpus uses outside the basic Arabic block is written out
 * in words instead of being handed to the launcher as a ligature it may not have.
 * The list is the complete set found in the corpus (20 characters), named from
 * UnicodeData.txt.
 */
final class WidgetText {

    private WidgetText() { }

    private static final Map<Character, String> OUT = new HashMap<>();

    static {
        OUT.put('\uFDFA', "صلى الله عليه وسلم");   // SALLALLAHOU ALAYHE WASALLAM
        OUT.put('\uFD41', "رضي الله عنه");          // RADI ALLAAHU ANH
        OUT.put('\uFD42', "رضي الله عنها");         // RADI ALLAAHU ANHAA
        OUT.put('\uFD43', "رضي الله عنهم");         // RADI ALLAAHU ANHUM
        OUT.put('\uFD44', "رضي الله عنهما");        // RADI ALLAAHU ANHUMAA
        OUT.put('\uFD45', "رضي الله عنهن");         // RADI ALLAAHU ANHUNNA
        OUT.put('\uFD40', "رحمه الله");             // RAHIMAHU ALLAAH
        OUT.put('\uFD47', "عليه السلام");           // ALAYHI AS-SALAAM
        OUT.put('\uFD48', "عليهم السلام");          // ALAYHIM AS-SALAAM
        OUT.put('\uFD49', "عليهما السلام");         // ALAYHIMAA AS-SALAAM
        OUT.put('\uFD4A', "عليه الصلاة والسلام");   // ALAYHI AS-SALAATU WAS-SALAAM
        OUT.put('\uFD4D', "عليها السلام");          // ALAYHAA AS-SALAAM
        OUT.put('\uFD4E', "تبارك وتعالى");          // TABAARAKA WA-TAAALAA
        OUT.put('\uFDFE', "سبحانه وتعالى");         // SUBHAANAHU WA TAAALAA
        OUT.put('\uFDFF', "عز وجل");                // AZZA WA JALL
        OUT.put('\uFD3E', "«");                     // ORNATE LEFT PARENTHESIS
        OUT.put('\uFD3F', "»");                     // ORNATE RIGHT PARENTHESIS
    }

    /** True for a character the launcher can be trusted to draw. */
    static boolean safe(char ch) {
        if (ch >= '\u0600' && ch <= '\u06FF') return true;   // Arabic
        if (ch == '\u200C' || ch == '\u200D' || ch == '\u200F') return true; // joiners, RLM
        if (ch == '\u2026' || ch == '\u2013' || ch == ' ' || ch == '\n') return true;
        if (ch >= '0' && ch <= '9') return true;
        if (ch >= 'a' && ch <= 'z') return true;
        if (ch >= 'A' && ch <= 'Z') return true;
        return ".,:;!?()[]{}-–/%".indexOf(ch) >= 0;
    }

    /** Rewrites what the launcher cannot draw, and drops anything unknown. */
    static String forWidget(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            String rep = OUT.get(ch);
            if (rep != null) {
                b.append(rep);
            } else if (safe(ch)) {
                b.append(ch);
            }
            // anything else is dropped: no box on his launcher, ever
        }
        return b.toString();
    }
}
