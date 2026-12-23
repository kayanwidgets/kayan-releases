#!/usr/bin/env python3
"""Import the matched occasions of «البيان والتعريف» into the database.

Each row keeps the book's own words, the page it came from, and the match score.
Nothing is paraphrased and nothing is generated.
"""
import json, re, sqlite3

DB = "/workspace/hadith/work/hadith.db"
IN = "/workspace/hadith/work/asbab_match.json"
UI = re.compile(r'تحميل الصفحة (التالية|السابقة)')

def main():
    recs = json.load(open(IN, encoding="utf-8"))
    c = sqlite3.connect(DB)
    c.execute("""CREATE TABLE IF NOT EXISTS asbab(
                   hadith_id TEXT PRIMARY KEY, text TEXT, source TEXT, page INT, score REAL)""")
    rows = []
    for r in recs:
        t = re.sub(r'\s+', " ", UI.sub(" ", r["occasion"])).strip()
        if len(t) < 20:
            continue
        rows.append((r["hadith_id"], t,
                     "البيان والتعريف في أسباب ورود الحديث الشريف — ابن حمزة الحسيني",
                     r["page"], r["score"]))
    c.execute("delete from asbab")
    c.executemany("insert or replace into asbab values (?,?,?,?,?)", rows)
    c.commit()
    print("imported", len(rows), "of", len(recs), "matched")
    for r in c.execute("select hadith_id, page, substr(text,1,90) from asbab order by random() limit 4"):
        print(r)

if __name__ == "__main__":
    main()
