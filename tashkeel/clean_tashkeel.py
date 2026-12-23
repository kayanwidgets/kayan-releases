import sqlite3, html, re
db = sqlite3.connect('/workspace/hadith/work/hadith.db')
rows = db.execute("select hadith_id,matn from tashkeel").fetchall()
upd = []
n = 0
for hid, m in rows:
    if not m:
        continue
    c = html.unescape(m).replace('\u00a0', ' ')
    c = re.sub(r'\s+', ' ', c).strip()
    if c != m:
        upd.append((c, hid))
        n += 1
db.executemany("update tashkeel set matn=? where hadith_id=?", upd)
db.commit()
print('tashkeel matns cleaned', n)
print('still containing &:', db.execute("select count(*) from tashkeel where matn like '%&%'").fetchone()[0])
