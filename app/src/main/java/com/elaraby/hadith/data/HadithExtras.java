package com.elaraby.hadith.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * The three tables that carry sourced material around a hadith: التخريج,
 * the other collections' wordings, and الشرح/الفوائد/معاني الكلمات/الدرجة.
 * Only rows the source marks `accepted` are ever returned; `review` rows are
 * unverified and stay out of the app.
 */
public final class HadithExtras {

    private HadithExtras() {}

    public static final class Takhrij {
        public List<String> books = new ArrayList<>();
        public boolean agreed;
        public String caveat = "";
        public String source = "";
    }

    public static final class Extra {
        public String explanation = "";
        public String benefits = "";
        public List<String[]> words = new ArrayList<>();
        public String grade = "";
        public String reference = "";
        public String source = "";
        public String sourceUrl = "";
        public float score;
    }

    public static final class Sharh {
        public String kind = "none";     // own | shared | none
        public String text = "";
        public int sourceRef;
        public String reason = "";
        /**
         * What the commentary is about: "" or "matn" means the hadith's own wording,
         * "isnad" means it explains the chain and its narrators only. The screen must
         * say so, or an isnad note reads as a commentary on the matn it never made.
         */
        public String scope = "";
    }

    /**
     * الشرح for a Muslim row, keyed by the hadith id. own = al-Nawawi explains this
     * very hadith; shared = he explains another narration of the same matn, and the
     * screen must say so; none = the edition carries no commentary for it.
     */
    public static Sharh sharh(Context c, String hadithId) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT kind, sharh, source_ref, reason, scope FROM " + sharhTable(hadithId)
                            + " WHERE hadith_id = ?",
                    new String[]{hadithId});
            try {
                if (!cur.moveToNext()) return null;
                Sharh s = new Sharh();
                s.kind = cur.getString(0) == null ? "none" : cur.getString(0);
                s.text = cur.getString(1) == null ? "" : cur.getString(1);
                s.sourceRef = cur.getInt(2);
                s.reason = cur.getString(3) == null ? "" : cur.getString(3);
                s.scope = cur.getString(4) == null ? "" : cur.getString(4);
                return s;
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Which commentary table a row belongs to. Both books carry the same three states in
     * the same columns, so the screen does not have to care which book it is reading.
     */
    private static String sharhTable(String hadithId) {
        return hadithId != null && hadithId.startsWith("bukhari:") ? "sharh_bukhari" : "sharh_muslim";
    }

    /** True when this book's commentary is part of the shipped data at all. */
    /**
     * الشرح الثاني — عمدة القاري للعيني، imported only for the hadiths the alignment could
     * verify; a row that is not there means the hadith stayed out and is counted, never
     * that the sharh said nothing.
     */
    public static Sharh sharhExtra(Context c, String hadithId) {
        return sharhExtra(c, hadithId, "umdat");
    }

    public static Sharh sharhExtra(Context c, String hadithId, String kind) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT kind, sharh, source_ref FROM sharh_extra WHERE hadith_id = ? AND kind = ?",
                    new String[]{hadithId, kind});
            try {
                if (!cur.moveToNext()) return null;
                Sharh s = new Sharh();
                s.kind = cur.getString(0) == null ? "none" : cur.getString(0);
                s.text = cur.getString(1) == null ? "" : cur.getString(1);
                s.sourceRef = cur.getInt(2);
                return s;
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * سبب ورود الحديث — from «البيان والتعريف» لابن حمزة, imported only where the entry's
     * own hadith text matched this row. Absent means it stayed out.
     */
    public static String asbab(Context c, String hadithId) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery("SELECT text FROM asbab WHERE hadith_id = ?",
                    new String[]{hadithId});
            try {
                return cur.moveToNext() ? (cur.getString(0) == null ? "" : cur.getString(0)) : null;
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean hasSharh(Context c, String coll) {
        if (!"bukhari".equals(coll) && !"muslim".equals(coll)) return false;
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
                    new String[]{sharhTable(coll + ":0")});
            try {
                return cur.moveToNext();
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static final class Parallel {
        public String otherId = "";
        public String collection = "";
        public String text = "";
        public float score;
    }

    public static String collectionName(String slug) {
        if (slug == null) return "";
        switch (slug) {
            case "bukhari": return "صحيح البخاري";
            case "muslim": return "صحيح مسلم";
            case "abudawud": return "سنن أبي داود";
            case "tirmidhi": return "سنن الترمذي";
            case "nasai": return "سنن النسائي";
            case "ibnmajah": return "سنن ابن ماجه";
            case "malik": return "موطأ مالك";
            case "ahmad": return "مسند أحمد";
            case "darimi": return "سنن الدارمي";
            // an unknown slug is a Latin id: never let it reach the screen
            default: return "مجموعة أخرى";
        }
    }

    public static Takhrij takhrij(Context c, String hadithId) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT books, agreed_upon, caveat, source FROM takhrij WHERE hadith_id = ?",
                    new String[]{hadithId});
            try {
                if (!cur.moveToNext()) return null;
                Takhrij t = new Takhrij();
                t.agreed = cur.getInt(1) == 1;
                t.caveat = clean(cur.getString(2));
                t.source = clean(cur.getString(3));
                String books = cur.getString(0);
                if (books != null && !books.isEmpty()) {
                    try {
                        JSONArray arr = new JSONArray(books);
                        for (int i = 0; i < arr.length(); i++) {
                            String name = collectionName(arr.optString(i, ""));
                            if (!name.isEmpty() && !t.books.contains(name)) t.books.add(name);
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (t.books.isEmpty() && t.caveat.isEmpty()) return null;
                return t;
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** Highest-scoring accepted entry; anything in `review` is never shown. */
    public static Extra extra(Context c, String hadithId) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT explanation, benefits, words_meanings, grade, reference, source, source_url, score "
                            + "FROM extras WHERE hadith_id = ? AND status = 'accepted' "
                            + "ORDER BY score DESC LIMIT 1", new String[]{hadithId});
            try {
                if (!cur.moveToNext()) return null;
                Extra e = new Extra();
                e.explanation = clean(cur.getString(0));
                e.benefits = clean(cur.getString(1));
                e.grade = clean(cur.getString(3));
                e.reference = clean(cur.getString(4));
                e.source = clean(cur.getString(5));
                e.sourceUrl = clean(cur.getString(6));
                e.score = (float) cur.getDouble(7);
                String words = cur.getString(2);
                if (words != null && !words.isEmpty()) {
                    try {
                        JSONArray arr = new JSONArray(words);
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            String w = o.optString("word", "").trim();
                            String m = o.optString("meaning", "").trim();
                            if (!w.isEmpty() && !m.isEmpty()) e.words.add(new String[]{w, m});
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (isEmpty(e)) return null;
                return e;
            } finally {
                cur.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Parallel> parallels(Context c, String hadithId, int limit) {
        List<Parallel> out = new ArrayList<>();
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT other_id, collection, text, score FROM parallels WHERE hadith_id = ? "
                            + "ORDER BY score DESC LIMIT ?",
                    new String[]{hadithId, String.valueOf(limit)});
            try {
                while (cur.moveToNext()) {
                    Parallel p = new Parallel();
                    p.otherId = clean(cur.getString(0));
                    p.collection = collectionName(cur.getString(1));
                    p.text = clean(cur.getString(2));
                    p.score = (float) cur.getDouble(3);
                    if (!p.text.isEmpty()) out.add(p);
                }
            } finally {
                cur.close();
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static boolean isEmpty(Extra e) {
        return e.explanation.isEmpty() && e.benefits.isEmpty() && e.grade.isEmpty()
                && e.words.isEmpty();
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    /** A narration that shares a printed number with the row the reader is on. */
    public static final class Narration {
        public String id = "";
        public int number;
        public String snippet = "";
    }

    /** The other narrations filed under the same printed number as this row's parent. */
    public static List<Narration> narrations(Context c, String parentId, int limit) {
        List<Narration> out = new ArrayList<>();
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT h.id, h.ref_number, substr(COALESCE(NULLIF(h.matn_display,''), h.text),1,140) "
                            + "FROM narration_group g JOIN hadiths h ON h.id = g.hadith_id "
                            + "WHERE g.parent_id = ? ORDER BY h.ref_number, h.id LIMIT ?",
                    new String[]{parentId, String.valueOf(limit)});
            try {
                while (cur.moveToNext()) {
                    Narration n = new Narration();
                    n.id = clean(cur.getString(0));
                    n.number = cur.getInt(1);
                    n.snippet = clean(cur.getString(2));
                    if (!n.id.isEmpty()) out.add(n);
                }
            } finally {
                cur.close();
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** The row this narration belongs under, or null when it stands on its own. */
    public static Narration parentOf(Context c, String hadithId) {
        try {
            SQLiteDatabase db = ContentDb.open(c);
            Cursor cur = db.rawQuery(
                    "SELECT g.parent_id, h.ref_number "
                            + "FROM narration_group g JOIN hadiths h ON h.id = g.parent_id "
                            + "WHERE g.hadith_id = ?",
                    new String[]{hadithId});
            try {
                if (!cur.moveToNext()) return null;
                Narration n = new Narration();
                n.id = clean(cur.getString(0));
                n.number = cur.getInt(1);
                return n.id.isEmpty() ? null : n;
            } finally {
                cur.close();
            }
        } catch (Exception ignored) {
            return null;
        }
    }
}
