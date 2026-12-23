#!/usr/bin/env python3
"""Import the aligned عمدة القاري blocks into the database as a second sharh.

Acceptance (all must hold, otherwise the hadith stays out and is counted):
  - the block's coverage of the matn's words is >= 0.60
  - the block is cut at 2,500 words, so a long gap cannot swallow the next
    hadith's explanation and attribute it to this one
Nothing is invented: the text is the printed page's text, and the source_ref is
the shamela page id the block starts on.
"""
import json, re, sqlite3, sys

DB = "/workspace/hadith/work/hadith.db"
MATCH = "/workspace/hadith/work/irshad_match.json"
CAP = 2500
MINCOVER = 0.60
UI = re.compile(r'تحميل الصفحة (التالية|السابقة)')

HAR = re.compile(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
HON = re.compile(r'صلى الله عليه وسلم|صلى الله عليه وَسلم|صلى الله عَلَيْهِ وَسلم|صلي الله عليه وسلم')
NON = re.compile(r'[^\u0621-\u064a0-9 ]+')

def norm(s):
    s = HAR.sub("", s or "")
    s = HON.sub(" ", s)
    s = NON.sub(" ", s)
    return re.sub(r'\s+', " ", s).strip()

def main():
    recs = json.load(open(MATCH, encoding="utf-8"))
    c = sqlite3.connect(DB)
    mp = {r[0]: r[1] for r in c.execute("select id, matn_plain from hadiths where coll='bukhari'")}
    c.execute("""CREATE TABLE IF NOT EXISTS sharh_extra(
                   hadith_id TEXT, kind TEXT, sharh TEXT, source_ref INT,
                   source TEXT, cover REAL, PRIMARY KEY(hadith_id, kind))""")
    order = [r[0] for r in c.execute("select id from hadiths where coll='bukhari' order by number")]
    at = {h: i for i, h in enumerate(order)}
    def own_cover(txt, hid):
        bset = set(norm(txt).split())
        i = at[hid]
        def cov(j):
            if j < 0 or j >= len(order):
                return 0.0
            ws = norm(mp.get(order[j])).split()
            return sum(1 for w in ws if w in bset) / max(1, len(ws))
        return cov(i), cov(i - 1), cov(i + 1)
    rows, drops = [], {"cover": 0, "short": 0, "shifted": 0}
    for r in recs:
        txt = UI.sub(" ", r["sharh"])
        txt = re.sub(r'\s+', " ", txt).strip()
        words = txt.split()
        if len(words) > CAP:
            txt = " ".join(words[:CAP])
        ws = norm(mp.get(r["hadith_id"])).split()
        if len(ws) < 5:
            drops["short"] += 1
            continue
        cover, prev_c, next_c = own_cover(txt, r["hadith_id"])
        if cover < MINCOVER:
            drops["cover"] += 1
            continue
        # a block that explains the next hadith better than this one is shifted:
        # leave it out rather than attribute one hadith's sharh to another
        if cover <= max(prev_c, next_c):
            drops["shifted"] += 1
            continue
        rows.append((r["hadith_id"], "irshad", txt, r["page"],
                     "إرشاد الساري لشرح صحيح البخاري — القسطلاني", round(cover, 3)))
    c.execute("delete from sharh_extra where kind='irshad'")
    c.executemany("insert or replace into sharh_extra values (?,?,?,?,?,?)", rows)
    c.commit()
    n = c.execute("select count(*) from sharh_extra where kind='irshad'").fetchone()[0]
    print("imported", n, "of", len(recs), "anchored; dropped", drops)
    for r in c.execute("select hadith_id, source_ref, cover, substr(sharh,1,100) from sharh_extra "
                       "where kind='irshad' order by random() limit 4"):
        print(r)

if __name__ == "__main__":
    main()
