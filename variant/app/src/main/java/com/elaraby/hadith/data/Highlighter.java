package com.elaraby.hadith.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the query words inside the original Arabic wording so the results list
 * can emphasise them. Matching happens on the normalised form, then each match
 * is mapped back to real character offsets in the stored text.
 */
public final class Highlighter {

    public static final class Span {
        public final int start;
        public final int end;
        public Span(int start, int end) { this.start = start; this.end = end; }
    }

    private Highlighter() {}

    public static List<Span> spans(String original, String query) {
        List<Span> out = new ArrayList<>();
        if (original == null || query == null) return out;
        String normQuery = ArabicText.normalize(query).trim();
        if (normQuery.isEmpty()) return out;

        ArabicText.Normalized n = ArabicText.normalizeWithMap(original);
        String hay = n.text;

        for (String token : normQuery.split(" ")) {
            if (token.isEmpty()) continue;
            int from = 0;
            while (true) {
                int at = hay.indexOf(token, from);
                if (at < 0) break;
                boolean leftOk = at == 0 || hay.charAt(at - 1) == ' ';
                int endIdx = at + token.length() - 1;
                boolean rightOk = endIdx + 1 >= hay.length() || hay.charAt(endIdx + 1) == ' ';
                if (leftOk && rightOk) {
                    int s = n.origin[at];
                    int e = n.origin[endIdx] + 1;
                    out.add(new Span(s, e));
                }
                from = at + token.length();
            }
        }
        // merge overlapping spans
        out.sort((a, b) -> Integer.compare(a.start, b.start));
        List<Span> merged = new ArrayList<>();
        for (Span s : out) {
            if (!merged.isEmpty() && s.start <= merged.get(merged.size() - 1).end) {
                Span last = merged.remove(merged.size() - 1);
                merged.add(new Span(last.start, Math.max(last.end, s.end)));
            } else {
                merged.add(s);
            }
        }
        return merged;
    }
}
