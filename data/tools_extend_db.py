#!/usr/bin/env python3
"""Add the lookup tables the app needs on top of the delivered database.
Input : work/hadith-bukhari-muslim.sqlite (from build_db.py, unmodified)
Output: ../app/src/main/assets/hadith.db
Hadith records are not changed; only derived tables are added.
"""
import json, os, re, shutil, sqlite3, sys

SRC = "work/hadith-bukhari-muslim.sqlite"
DST = "../app/src/main/assets/hadith.db"
HARAKAT = re.compile("[\u064B-\u0652\u0670\u0640]")
AR_ONLY = re.compile(r"[^\u0621-\u064A\s]")
TR = str.maketrans({"أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا", "ى": "ي", "ة": "ه"})

def norm(s):
    s = HARAKAT.sub("", s or "")
    s = s.translate(TR)
    s = AR_ONLY.sub(" ", s)
    return re.sub(r"\s+", " ", s).strip()

def main():
    if not os.path.exists(SRC):
        sys.exit("missing " + SRC)
    os.makedirs(os.path.dirname(DST), exist_ok=True)
    if os.path.exists(DST):
        os.remove(DST)
    shutil.copyfile(SRC, DST)
    db = sqlite3.connect(DST)
    c = db.cursor()
    c.execute("PRAGMA journal_mode=off")

    c.execute("DROP TABLE IF EXISTS numbers")
    c.execute("CREATE TABLE numbers(coll TEXT, number INT, hadith_id TEXT)")
    rows = []
    for hid, coll, njson, abd in c.execute("SELECT id, coll, numbers_json, abd_baqi FROM hadiths"):
        try:
            d = json.loads(njson or "{}")
        except Exception:
            d = {}
        seen = set()
        for n in d.get("printed") or []:
            try:
                n = int(n)
            except Exception:
                continue
            if n not in seen:
                seen.add(n); rows.append((coll, n, hid))
        if abd:
            try:
                a = int(abd)
                if a not in seen:
                    seen.add(a); rows.append((coll, a, hid))
            except Exception:
                pass
    c.executemany("INSERT INTO numbers VALUES (?,?,?)", rows)
    c.execute("CREATE INDEX i_numbers ON numbers(coll, number)")

    c.execute("DROP TABLE IF EXISTS kitabs")
    c.execute("""CREATE TABLE kitabs AS SELECT coll, kitab_n, kitab_title, count(*) AS n
                 FROM hadiths GROUP BY coll, kitab_n ORDER BY coll, kitab_n""")
    c.execute("DROP TABLE IF EXISTS babs")
    c.execute("""CREATE TABLE babs AS SELECT coll, kitab_n, bab_n, bab_title, count(*) AS n
                 FROM hadiths GROUP BY coll, kitab_n, bab_n ORDER BY coll, kitab_n, bab_n""")
    c.execute("CREATE INDEX i_babs ON babs(coll, kitab_n, bab_n)")
    c.execute("ALTER TABLE kitabs ADD COLUMN title_plain TEXT")
    c.execute("ALTER TABLE babs ADD COLUMN title_plain TEXT")
    for rid, t in c.execute("SELECT rowid, kitab_title FROM kitabs").fetchall():
        c.execute("UPDATE kitabs SET title_plain=? WHERE rowid=?", (norm(t), rid))
    for rid, t in c.execute("SELECT rowid, bab_title FROM babs").fetchall():
        c.execute("UPDATE babs SET title_plain=? WHERE rowid=?", (norm(t), rid))

    c.execute("DROP TABLE IF EXISTS narr_fts")
    c.execute("CREATE VIRTUAL TABLE narr_fts USING fts5(names)")
    nrows = []
    for rid, hid, njson in c.execute("SELECT rowid, id, narrators FROM hadiths"):
        try:
            names = [x.get("name") or "" for x in json.loads(njson or "[]")]
        except Exception:
            names = []
        nrows.append((rid, norm(" | ".join(names))))
    c.executemany("INSERT INTO narr_fts(rowid, names) VALUES (?,?)", nrows)

    c.execute("CREATE TABLE IF NOT EXISTS app_meta(key TEXT PRIMARY KEY, value TEXT)")
    c.execute("INSERT OR REPLACE INTO app_meta VALUES ('schema_version','1')")
    c.execute("INSERT OR REPLACE INTO app_meta VALUES ('records',(SELECT count(*) FROM hadiths))")
    db.commit()
    db.execute("VACUUM")
    db.close()

    db = sqlite3.connect(DST)
    print("numbers", db.execute("select count(*) from numbers").fetchone()[0])
    print("kitabs ", db.execute("select count(*) from kitabs").fetchone()[0])
    print("babs   ", db.execute("select count(*) from babs").fetchone()[0])
    print("size   %.1f MB" % (os.path.getsize(DST) / 1e6))
    print("title_plain sample", db.execute("select kitab_title,title_plain from kitabs where coll='bukhari' limit 2").fetchall())
    db.close()

main()
