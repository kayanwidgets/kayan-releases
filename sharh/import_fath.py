import json, sqlite3, sys, collections

DB = '/workspace/hadith/app/src/main/assets/hadith.db'
BYREF = '/tmp/fath_by_ref.json'
ROWMAP = '/downloads/fath_rowmap-af46657c.jsonl'

d = json.load(open(BYREF, encoding='utf-8'))
refs = d['refs']
moved = {int(k): v[0] for k, v in d['shared_moved'].items()}
evidence = {e['ref']: e for e in d.get('absent_evidence', [])}
rows = [json.loads(l) for l in open(ROWMAP, encoding='utf-8')]

def ar(n):
    return ''.join('٠١٢٣٤٥٦٧٨٩'[int(c)] if c.isdigit() else c for c in str(n))

db = sqlite3.connect(DB)
db.text_factory = str
known = {r[0] for r in db.execute("SELECT id FROM hadiths WHERE coll='bukhari'")}

db.execute("DROP TABLE IF EXISTS sharh_bukhari")
db.execute("CREATE TABLE sharh_bukhari(hadith_id TEXT PRIMARY KEY, kind TEXT, sharh TEXT, source_ref INTEGER, reason TEXT)")

counts = collections.Counter()
seen = set()
missing = []
for r in rows:
    hid, ref, status = r['id'], r['ref'], r['status']
    if hid not in known:
        missing.append(hid); continue
    if status == 'verified':
        e = refs.get(str(ref))
        text = (e or {}).get('sharh', '') or ''
        kind, src = 'own', ref
        reason = ''
    elif status == 'shared':
        # the commentary sits under the neighbouring entry it was quoted from; a split record
        # whose own ref carries the commentary takes that one instead
        nb = moved.get(ref)
        text = ((refs.get(str(nb)) or {}).get('sharh') or '') if nb is not None else ''
        src = nb
        if not text:
            text = (refs.get(str(ref)) or {}).get('sharh') or ''
            src = ref
        kind = 'shared' if text else 'none'
        reason = '' if text else 'لم يشرحه ابن حجر في هذا الموضع من فتح الباري'
    else:
        text, kind, src = '', 'none', ref
        ev = evidence.get(ref)
        if ev and ev.get('after_number') and ev.get('before_number'):
            reason = ('لم يشرحه ابن حجر في هذا الموضع من فتح الباري؛ يقع بين شرح الحديثين '
                      + ar(ev['after_number']) + ' و' + ar(ev['before_number']))
        else:
            reason = 'لم يشرحه ابن حجر في هذا الموضع من فتح الباري'
    db.execute("INSERT OR REPLACE INTO sharh_bukhari(hadith_id,kind,sharh,source_ref,reason) VALUES(?,?,?,?,?)",
               (hid, kind, text, src, reason))
    counts[kind] += 1
    seen.add(hid)

# every bukhari hadith must carry a row: the ones the rowmap skipped are absences
for hid in known - seen:
    db.execute("INSERT OR REPLACE INTO sharh_bukhari(hadith_id,kind,sharh,source_ref,reason) VALUES(?,?,?,?,?)",
               (hid, 'none', '', None, 'لم يشرحه ابن حجر في هذا الموضع من فتح الباري'))
    counts['none'] += 1
    missing.append(hid)

db.commit()
q = db.execute("SELECT kind, count(*), sum(length(sharh)), max(length(sharh)) FROM sharh_bukhari GROUP BY kind").fetchall()
print('inserted', dict(counts), 'rows total', db.execute("SELECT count(*) FROM sharh_bukhari").fetchone()[0])
print('by kind (kind, rows, chars, maxlen):', q)
print('rowmap ids not in hadiths:', len(missing))
