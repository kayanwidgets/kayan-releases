package com.elaraby.hadith.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Reads of the hadith content; writes of the user's own data. */
public final class HadithRepository {

    public static final String BUKHARI = "bukhari";
    public static final String MUSLIM = "muslim";
    public static final String ALL = null;
    /** Result ordering. */
    public static final String SORT_RELEVANCE = null, SORT_RECENT = "recent",
            SORT_NUMBER = "number", SORT_COLLECTION = "collection";

    private static HadithRepository instance;

    private final SQLiteDatabase content;
    private final UserDb user;
    private Boolean ftsAvailable;

    private HadithRepository(Context ctx) {
        this.content = ContentDb.open(ctx);
        this.user = UserDb.get(ctx);
    }

    public static synchronized HadithRepository get(Context ctx) {
        if (instance == null) instance = new HadithRepository(ctx.getApplicationContext());
        return instance;
    }

    public boolean hasData() {
        return total() > 0;
    }

    // ---------------------------------------------------------------- search

    public static final class Hit {
        public String id = "";
        public String coll = "";
        public Integer number;
        public String abdBaqi = "";
        public String text = "";
        public String matn = "";
        public String kitabTitle = "";
        public String babTitle = "";
        public String companion = "";
        public long rid;
        /** true when the row came from a book or chapter whose title matched, not its text */
        public boolean fromBab;
        public List<Highlighter.Span> spans = new ArrayList<>();

        public String citation() {
            if (MUSLIM.equals(coll) && abdBaqi != null && !abdBaqi.isEmpty()) return abdBaqi;
            return number == null ? "" : String.valueOf(number);
        }
    }

    public static final class Kitab {
        public int n, count;
        public String title = "";
    }

    public static final class Bab {
        public int n, count;
        public String title = "";
    }

    /**
     * Hadith text first, then narrator names, then book and chapter names, so a
     * name search never buries a wording match.
     */
    public List<Hit> search(String rawQuery, String coll, int limit, int offset) {
        return search(rawQuery, coll, SORT_RELEVANCE, limit, offset);
    }

    public List<Hit> search(String rawQuery, String coll, String sort, int limit, int offset) {
        List<Hit> out = new ArrayList<>();
        if (rawQuery == null) return out;
        String q = rawQuery.trim();
        if (q.isEmpty()) return out;

        if (ArabicText.isNumericQuery(q)) {
            int n = ArabicText.numericValue(q);
            if (n > 0) out.addAll(byNumber(n, coll, limit));
            sortHits(out, sort);
            return out;
        }

        String norm = ArabicText.normalize(q).trim();
        if (norm.isEmpty()) return out;

        // Narrator names need no index of their own: the body index carries the whole
        // isnad, so a name search is a wording search over text_plain.
        // The index only holds the standalone form of a word. A word that also occurs with a
        // prefix («بالصبر», «والحمد») is a different token there, so MATCH returns a subset:
        // «الصبر» 10 of 14, «الحمد» 111 of 119. Comparing the two counts and serving the plain
        // column when it holds more makes the search complete rather than merely non-empty;
        // when the index already has everything, its relevance order is kept.
        int indexed = countIndexed(norm, coll);
        int plain = countPlain(norm, coll);
        if (plain > indexed) {
            out.addAll(likeSearch(norm, coll, limit, offset, sort));
        } else {
            out.addAll(bodySearch(norm, coll, limit, offset, sort));
        }
        if (out.size() < limit) addNew(out, bookSearch(norm, coll, limit), limit);
        sortHits(out, sort);
        return out;
    }

    private static void sortHits(List<Hit> hits, String sort) {
        if (sort == null || sort.isEmpty()) return;
        java.util.Comparator<Hit> cmp;
        if (SORT_RECENT.equals(sort)) {
            cmp = (a, b) -> Long.compare(b.rid, a.rid);
        } else if (SORT_NUMBER.equals(sort)) {
            cmp = (a, b) -> Integer.compare(a.number == null ? Integer.MAX_VALUE : a.number,
                    b.number == null ? Integer.MAX_VALUE : b.number);
        } else if (SORT_COLLECTION.equals(sort)) {
            cmp = (a, b) -> {
                int c = a.coll.compareTo(b.coll);
                if (c != 0) return c;
                return Integer.compare(a.number == null ? Integer.MAX_VALUE : a.number,
                        b.number == null ? Integer.MAX_VALUE : b.number);
            };
        } else {
            return;
        }
        java.util.Collections.sort(hits, cmp);
    }

    /** rows the index holds for this query */
    private int countIndexed(String norm, String coll) {
        if (!ftsAvailable()) return 0;
        try {
            Cursor c = content.rawQuery(
                    "SELECT count(*) FROM fts WHERE fts MATCH ?", new String[]{ftsExpr(norm)});
            try {
                return c.moveToFirst() ? c.getInt(0) : 0;
            } finally {
                c.close();
            }
        } catch (Exception e) {
            return 0;
        }
    }

    /** rows the text itself holds, prefix forms included */
    private int countPlain(String norm, String coll) {
        StringBuilder sql = new StringBuilder("SELECT count(*) FROM hadiths h WHERE 1=1");
        List<String> a = new ArrayList<>();
        for (String t : norm.split(" ")) {
            if (t.isEmpty()) continue;
            sql.append(" AND h.text_plain LIKE ?");
            a.add("%" + t + "%");
        }
        if (coll != null) { sql.append(" AND h.coll = ?"); a.add(coll); }
        try {
            Cursor c = content.rawQuery(sql.toString(), a.toArray(new String[0]));
            try {
                return c.moveToFirst() ? c.getInt(0) : 0;
            } finally {
                c.close();
            }
        } catch (Exception e) {
            return 0;
        }
    }

    public int countMatches(String rawQuery, String coll) {
        if (rawQuery == null) return 0;
        String q = rawQuery.trim();
        if (q.isEmpty()) return 0;
        if (ArabicText.isNumericQuery(q)) {
            int n = ArabicText.numericValue(q);
            return n > 0 ? byNumber(n, coll, 200).size() : 0;
        }
        String norm = ArabicText.normalize(q).trim();
        if (norm.isEmpty()) return 0;
        return Math.max(countIndexed(norm, coll), countPlain(norm, coll));
    }

    private List<Hit> bodySearch(String norm, String coll, int limit, int offset) {
        return bodySearch(norm, coll, limit, offset, SORT_RELEVANCE);
    }

    /** Ordering happens in SQL, so it holds across pages and not only inside one. */
    private static String orderFor(String sort, boolean indexed) {
        if (SORT_NUMBER.equals(sort))
            return " ORDER BY h.ref_number IS NULL, h.ref_number, h.coll, h.kitab_n, h.bab_n";
        if (SORT_COLLECTION.equals(sort))
            return " ORDER BY h.coll, h.ref_number IS NULL, h.ref_number, h.kitab_n, h.bab_n";
        if (SORT_RECENT.equals(sort)) return " ORDER BY h.rowid DESC";
        // «الأكثر صلة»: the index's own relevance score when the index holds the rows; on the
        // plain path a shorter hadith that contains the word is the denser match
        if (indexed) return " ORDER BY bm25(fts)";
        return " ORDER BY length(h.text_plain), h.coll, h.kitab_n, h.bab_n, h.ref_number IS NULL, h.ref_number";
    }

    private List<Hit> bodySearch(String norm, String coll, int limit, int offset, String sort) {
        if (ftsAvailable()) {
            String sql = "SELECT h.id, h.coll, h.ref_number AS number, h.abd_baqi, h.text, h.kitab_title, h.bab_title, h.narrators, COALESCE(NULLIF(h.matn_display,''), h.text) AS matn "
                    + ", h.rowid FROM fts JOIN hadiths h ON h.rowid = fts.rowid WHERE fts MATCH ?" + collClause(coll)
                    + orderFor(sort, true) + " LIMIT ? OFFSET ?";
            List<String> a = new ArrayList<>();
            a.add(ftsExpr(norm));
            if (coll != null) a.add(coll);
            a.add(String.valueOf(limit));
            a.add(String.valueOf(offset));
            try {
                return readHits(sql, a.toArray(new String[0]));
            } catch (Exception ignored) {
                // a SQLite without bm25(): same query, fixed order
                String plain = sql.replace(orderFor(sort, true), orderFor(sort, false));
                try {
                    return readHits(plain, a.toArray(new String[0]));
                } catch (Exception ignored2) {
                }
            }
        }
        return likeSearch(norm, coll, limit, offset, sort);
    }

    /** The plain-column search: slower, but it finds text the index missed. */
    private List<Hit> likeSearch(String norm, String coll, int limit, int offset, String sort) {
        StringBuilder sql = new StringBuilder(
                "SELECT h.id, h.coll, h.ref_number AS number, h.abd_baqi, h.text, h.kitab_title, h.bab_title, h.narrators, COALESCE(NULLIF(h.matn_display,''), h.text) AS matn, h.rowid FROM hadiths h WHERE 1=1");
        List<String> a = new ArrayList<>();
        for (String t : norm.split(" ")) {
            if (t.isEmpty()) continue;
            sql.append(" AND h.text_plain LIKE ?");
            a.add("%" + t + "%");
        }
        if (coll != null) { sql.append(" AND h.coll = ?"); a.add(coll); }
        sql.append(orderFor(sort, false));
        sql.append(" LIMIT ? OFFSET ?");
        a.add(String.valueOf(limit));
        a.add(String.valueOf(offset));
        return readHits(sql.toString(), a.toArray(new String[0]));
    }

    private List<Hit> bookSearch(String norm, String coll, int limit) {
        List<Hit> out = new ArrayList<>();
        String pattern = "%" + norm + "%";
        List<int[]> ranges = new ArrayList<>();   // {kitab_n, bab_n} ; bab_n 0 = whole kitab
        String sql = "SELECT kitab_n, -1 FROM (SELECT DISTINCT kitab_n, kitab_title FROM hadiths h"
                + " WHERE 1=1" + collClause(coll) + ") WHERE kitab_title LIKE ?"
                + " UNION ALL SELECT kitab_n, bab_n FROM (SELECT DISTINCT kitab_n, bab_n, bab_title"
                + " FROM hadiths h WHERE 1=1" + collClause(coll) + ") WHERE bab_title LIKE ?"
                + " LIMIT 12";
        List<String> a = new ArrayList<>();
        if (coll != null) a.add(coll);
        a.add(pattern);
        if (coll != null) a.add(coll);
        a.add(pattern);
        try {
            Cursor c = content.rawQuery(sql, a.toArray(new String[0]));
            try {
                while (c.moveToNext()) ranges.add(new int[]{c.getInt(0), c.getInt(1)});
            } finally {
                c.close();
            }
        } catch (Exception ignored) {
        }
        int before = out.size();
        for (int[] r : ranges) {
            if (out.size() >= limit) break;
            String where = r[1] < 0 ? "h.kitab_n = ?" : "(h.kitab_n = ? AND h.bab_n = ?)";
            String q = "SELECT h.id, h.coll, h.ref_number AS number, h.abd_baqi, h.text, h.kitab_title, h.bab_title, h.narrators "
                    + "FROM hadiths h WHERE " + where + collClause(coll)
                    + " ORDER BY h.kitab_n, h.bab_n, h.ref_number IS NULL, h.ref_number LIMIT ?";
            List<String> args = new ArrayList<>();
            args.add(String.valueOf(r[0]));
            if (r[1] >= 0) args.add(String.valueOf(r[1]));
            if (coll != null) args.add(coll);
            args.add(String.valueOf(Math.min(limit, 40)));
            out.addAll(readHits(q, args.toArray(new String[0])));
        }
        // everything from here came from a chapter title: the result list marks it «من الباب»
        for (int i = before; i < out.size(); i++) out.get(i).fromBab = true;
        return out;
    }

    private List<Hit> byNumber(int number, String coll, int limit) {
        // جدول numbers بيجمع كل رقم مطبوع للحديث: الحديث المطبوع برقمين («4033، 4034»)
        // بيتلاقى بالرقمين، بدل ما الرقم التاني يبقى بلا نتيجة
        String sql = "SELECT h.id, h.coll, h.ref_number AS number, h.abd_baqi, h.text, h.kitab_title, h.bab_title, h.narrators "
                + "FROM numbers n JOIN hadiths h ON h.id = n.hadith_id WHERE n.num = ?"
                + (coll != null ? " AND n.coll = ?" : "")
                + " ORDER BY h.coll, h.kitab_n, h.bab_n, h.ref_number LIMIT ?";
        List<String> a = new ArrayList<>();
        a.add(String.valueOf(number));
        if (coll != null) a.add(coll);
        a.add(String.valueOf(limit));
        return readHits(sql, a.toArray(new String[0]));
    }

    private List<Hit> readHits(String sql, String[] args) {
        List<Hit> out = new ArrayList<>();
        Cursor c = content.rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                Hit h = new Hit();
                h.id = c.getString(0);
                h.coll = c.getString(1);
                h.number = c.isNull(2) ? null : c.getInt(2);
                h.abdBaqi = c.isNull(3) ? "" : c.getString(3);
                h.text = flat(c.getString(4));
                h.kitabTitle = Hadith.cleanTitle(c.getString(5));
                h.babTitle = Hadith.cleanTitle(c.getString(6));
                h.companion = lastNarrator(c.getString(7));
                if (c.getColumnCount() > 8) {
                    h.matn = flat(c.getString(8));
                }
                if (c.getColumnCount() > 9) {
                    h.rid = c.getLong(9);
                }
                out.add(h);
            }
        } finally {
            c.close();
        }
        return out;
    }

    private static void addNew(List<Hit> out, List<Hit> more, int limit) {
        for (Hit h : more) {
            if (out.size() >= limit) return;
            boolean dup = false;
            for (Hit e : out) if (e.id.equals(h.id)) { dup = true; break; }
            if (!dup) out.add(h);
        }
    }

    private static String lastNarrator(String json) {
        if (json == null || json.isEmpty()) return "";
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String n = o.optString("name", "").trim();
                if (!n.isEmpty()) return n;
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    /** FTS5 phrase/prefix expression: every word, the last one as a prefix. */
    static String ftsExpr(String norm) {
        StringBuilder sb = new StringBuilder();
        String[] words = norm.split(" ");
        for (int i = 0; i < words.length; i++) {
            if (words[i].isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            // exact token, no trailing '*': with the wildcard «الصبر» also matched longer
            // words that merely start with it, and the result was neither complete nor exact
            sb.append('"').append(words[i].replace("\"", "")).append('"');
        }
        return sb.toString();
    }

    private boolean ftsAvailable() {
        if (ftsAvailable == null) {
            try {
                Cursor c = content.rawQuery("SELECT rowid FROM fts WHERE fts MATCH ? LIMIT 1",
                        new String[]{"\"ا\""});
                c.close();
                ftsAvailable = true;
            } catch (Exception e) {
                ftsAvailable = false;
            }
        }
        return ftsAvailable;
    }

    private static String collClause(String coll) {
        return coll == null ? "" : " AND h.coll = ?";
    }

    private static String[] args(String match, String coll) {
        return coll == null ? new String[]{match} : new String[]{match, coll};
    }

    // ---------------------------------------------------------------- detail


    /** One line of text: the source carries hard line breaks that would break a paragraph. */
    static String flat(String s) {
        if (s == null) return "";
        return s.replace('\u00a0', ' ').replaceAll("[\\r\\n\\t\\u2028\\u2029]+", " ")
                .replaceAll(" {2,}", " ").trim();
    }

    public Hadith get(String id) {
        Cursor c = content.rawQuery(
                "SELECT id, coll, ref_number AS number, abd_baqi, kitab_n, kitab_title, bab_n, bab_title, "
                        + "COALESCE(NULLIF(h.text_tashkeel,''), h.text) AS text, text_plain, narrators, "
                        + "COALESCE(NULLIF(matn_display,''), h.text) AS matn, "
                        + "(SELECT t.src FROM tashkeel t WHERE t.hadith_id = h.id) AS matn_src, "
                        + "(SELECT t.ref FROM tashkeel t WHERE t.hadith_id = h.id) AS matn_ref, "
                        + "(SELECT t.matn FROM tashkeel t WHERE t.hadith_id = h.id) AS matn_vowelized, "
                        + "(h.text_tashkeel IS NOT NULL AND h.text_tashkeel <> '') AS body_vowelized "
                        + "FROM hadiths h WHERE h.id = ?", new String[]{id});
        try {
            if (!c.moveToNext()) return null;
            Hadith h = new Hadith();
            h.id = c.getString(0);
            h.coll = c.getString(1);
            h.number = c.isNull(2) ? null : c.getInt(2);
            h.abdBaqi = c.isNull(3) ? "" : c.getString(3);
            h.kitabN = c.getInt(4);
            h.kitabTitle = Hadith.cleanTitle(c.getString(5));
            h.babN = c.getInt(6);
            h.babTitle = Hadith.cleanTitle(c.getString(7));
            h.text = flat(c.getString(8));
            h.textPlain = c.getString(9) == null ? "" : c.getString(9);
            h.narrators = parseNarrators(c.getString(10));
            h.matn = flat(c.getString(11));
            h.matnSrc = c.isNull(12) ? "" : c.getString(12);
            h.matnRef = c.isNull(13) ? "" : c.getString(13);
            h.matnVowelized = flat(c.isNull(14) ? "" : c.getString(14));
            // when the body itself was not spliced, the vowelized matn is shown as its own block
            h.matnBlock = c.getInt(15) == 0 && h.matnVowelized != null && !h.matnVowelized.trim().isEmpty();
            h.favourite = isFavourite(id);
            return h;
        } finally {
            c.close();
        }
    }

    private static List<String> parseNarrators(String json) {
        List<String> out = new ArrayList<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String n = o.optString("name", "").trim();
                if (!n.isEmpty()) out.add(n);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    // ---------------------------------------------------------------- browse

    public List<Kitab> kitabs(String coll) {
        List<Kitab> out = new ArrayList<>();
        // The bundled database carries the book and chapter on every hadith row; there is no
        // separate kitabs table in it, so the list is derived from the hadiths themselves.
        Cursor c = content.rawQuery(
                "SELECT kitab_n, MAX(kitab_title), COUNT(*) FROM hadiths WHERE coll = ? "
                        + "GROUP BY kitab_n ORDER BY kitab_n",
                new String[]{coll});
        try {
            while (c.moveToNext()) {
                Kitab k = new Kitab();
                k.n = c.getInt(0);
                k.title = Hadith.cleanTitle(c.getString(1));
                k.count = c.getInt(2);
                out.add(k);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public List<Bab> babs(String coll, int kitabN) {
        List<Bab> out = new ArrayList<>();
        Cursor c = content.rawQuery(
                "SELECT bab_n, MAX(bab_title), COUNT(*) FROM hadiths WHERE coll = ? AND kitab_n = ? "
                        + "GROUP BY bab_n ORDER BY bab_n",
                new String[]{coll, String.valueOf(kitabN)});
        try {
            while (c.moveToNext()) {
                Bab b = new Bab();
                b.n = c.getInt(0);
                b.title = Hadith.cleanTitle(c.getString(1));
                b.count = c.getInt(2);
                out.add(b);
            }
        } finally {
            c.close();
        }
        return out;
    }

    public List<Hit> byBab(String coll, int kitabN, int babN, int limit, int offset) {
        String where = babN > 0 ? "coll = ? AND kitab_n = ? AND bab_n = ?" : "coll = ? AND kitab_n = ?";
        List<String> a = new ArrayList<>();
        a.add(coll);
        a.add(String.valueOf(kitabN));
        if (babN > 0) a.add(String.valueOf(babN));
        a.add(String.valueOf(limit));
        a.add(String.valueOf(offset));
        return readHits("SELECT id, coll, ref_number AS number, abd_baqi, text, kitab_title, bab_title, narrators, COALESCE(NULLIF(matn_display,''), text) AS matn "
                + "FROM hadiths WHERE " + where + " ORDER BY bab_n, ref_number IS NULL, ref_number LIMIT ? OFFSET ?",
                a.toArray(new String[0]));
    }

    /** How many hadiths sit in one باب, or in the whole كتاب when babN is 0. */
    public int countInBab(String coll, int kitabN, int babN) {
        String where = babN > 0 ? "coll = ? AND kitab_n = ? AND bab_n = ?" : "coll = ? AND kitab_n = ?";
        List<String> a = new ArrayList<>();
        a.add(coll);
        a.add(String.valueOf(kitabN));
        if (babN > 0) a.add(String.valueOf(babN));
        Cursor c = content.rawQuery("SELECT count(*) FROM hadiths WHERE " + where, a.toArray(new String[0]));
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }

    public int total() {
        Cursor c = content.rawQuery("SELECT count(*) FROM hadiths", null);
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }

    public int countIn(String coll) {
        Cursor c = content.rawQuery("SELECT count(*) FROM hadiths WHERE coll = ?", new String[]{coll});
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }

    // ------------------------------------------------------------ favourites

    public boolean isFavourite(String id) {
        Cursor c = user.getReadableDatabase().rawQuery(
                "SELECT 1 FROM favourites WHERE hadith_id = ?", new String[]{id});
        try { return c.moveToFirst(); } finally { c.close(); }
    }

    public void setFavourite(String id, String coll, boolean on) {
        SQLiteDatabase db = user.getWritableDatabase();
        if (on) {
            ContentValues v = new ContentValues();
            v.put("hadith_id", id);
            v.put("coll", coll);
            v.put("added_at", System.currentTimeMillis());
            db.insertWithOnConflict("favourites", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        } else {
            db.delete("favourites", "hadith_id = ?", new String[]{id});
        }
    }

    public List<Hit> favourites() {
        return favourites(0);
    }

    /** limit 0 = all. The home screen asks for two, so it does not read the whole table. */
    public List<Hit> favourites(int limit) {
        List<String> ids = new ArrayList<>();
        Cursor f = user.getReadableDatabase().rawQuery(
                "SELECT hadith_id FROM favourites ORDER BY added_at DESC"
                        + (limit > 0 ? " LIMIT " + limit : ""), null);
        try { while (f.moveToNext()) ids.add(f.getString(0)); } finally { f.close(); }

        if (ids.isEmpty()) return new ArrayList<>();
        // one query for the whole set, then put it back in the order the reader saved it
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) in.append(i == 0 ? "?" : ",?");
        List<Hit> found = readHits(
                "SELECT id, coll, ref_number AS number, abd_baqi, text, kitab_title, bab_title, narrators, COALESCE(NULLIF(matn_display,''), text) AS matn "
                        + "FROM hadiths WHERE id IN (" + in + ")", ids.toArray(new String[0]));
        List<Hit> out = new ArrayList<>();
        for (String id : ids) {
            for (Hit h : found) {
                if (h.id.equals(id)) { out.add(h); break; }
            }
        }
        return out;
    }

    public int favouritesCount() {
        Cursor c = user.getReadableDatabase().rawQuery("SELECT count(*) FROM favourites", null);
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }
}
