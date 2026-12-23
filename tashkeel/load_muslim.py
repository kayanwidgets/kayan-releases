#!/usr/bin/env python3
"""Write the matched vowelized matns into the working database as `tashkeel`,
and drop a compact artifact into the repo under tashkeel/.
"""
import gzip, json, sqlite3

db = sqlite3.connect('/workspace/hadith/work/hadith.db')
db.execute("""CREATE TABLE IF NOT EXISTS tashkeel(
    hadith_id TEXT PRIMARY KEY, coll TEXT, matn TEXT, src TEXT, ref TEXT)""")
db.execute("DELETE FROM tashkeel")

mus = json.load(open('/workspace/hadith/work/tashkeel_muslim.json'))
rows = [(hid, 'muslim', v['matn'], 'sunnah.com (Abd al-Baqi numbering)', str(v['ref']))
        for hid, v in mus.items()]
db.executemany("INSERT OR REPLACE INTO tashkeel VALUES(?,?,?,?,?)", rows)
db.commit()
n = db.execute("select coll, count(*) from tashkeel group by coll").fetchall()
print('tashkeel rows by collection:', n)

# a compact, reviewable artifact for the repo: id -> vowelized matn + provenance
out = {hid: {'m': v['matn'], 'r': v['ref']} for hid, v in mus.items()}
with gzip.open('/workspace/hadith/kayan-releases/tashkeel/muslim-sunnah.json.gz', 'wt', encoding='utf-8') as f:
    json.dump(out, f, ensure_ascii=False)
print('wrote artifact for', len(out), 'rows')
