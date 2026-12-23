#!/usr/bin/env python3
"""Mirror the vowelized texts into the web bundle's data files.

Adds to each hadith object:
  tt - the vowelized body (isnad + matn) when the row has one
  ts - the edition that text follows
  tr - its page or hadith number
  tm - the vowelized matn, for rows whose body could not be spliced
Nothing is removed and the original t is untouched, so a row without a
vowelized text behaves exactly as before.
"""
import json, sqlite3

WEB = '/workspace/hadith/kayan-releases/web/data'
db = sqlite3.connect('/workspace/hadith/work/hadith.db')
rows = db.execute("""select h.id, h.text_tashkeel, t.src, t.ref, t.matn
                     from hadiths h left join tashkeel t on t.hadith_id = h.id
                     where h.text_tashkeel is not null and h.text_tashkeel <> ''
                        or t.matn is not null""").fetchall()
by_id = {r[0]: r for r in rows}
print('rows with something to mirror:', len(by_id))

for name in ('bukhari', 'muslim'):
    path = f'{WEB}/{name}.json'
    data = json.load(open(path, encoding='utf-8'))
    added = 0
    for h in data:
        r = by_id.get(h.get('i'))
        if not r:
            continue
        _, tt, src, ref, tm = r
        if tt:
            h['tt'] = tt
            h['ts'] = src or ''
            h['tr'] = ref or ''
            added += 1
        elif tm:
            h['tm'] = tm
            h['ts'] = src or ''
            h['tr'] = ref or ''
            added += 1
    json.dump(data, open(path, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
    print(name, 'hadiths', len(data), 'with vowelized data', added)
