#!/usr/bin/env python3
"""Cut every Bukhari matn out of the Dar al-Ta'sil pages and load it as tashkeel.

One skeleton over all downloaded pages, looked up with a word index (the rarest
word of the matn is the anchor, then the whole matn is confirmed exactly), and
the cut is taken from the original page text - so every haraka comes from the
printed page. A row whose whole matn is not found stays as it is and is counted.

usage: load_bukhari.py [--dry]
"""
import glob, json, os, re, sqlite3, sys

HAR = '\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640'
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')
SRC = 'صحيح البخاري - ط التأصيل (دار التأصيل، القاهرة، ١٤٣٣/٢٠١٢)'


def prepare(text):
    t = FOOT.sub(' ', TAG.sub('', text))
    letters, idx = [], []
    for i, ch in enumerate(t):
        c = ch.translate(TRANS)
        if c in HAR or ch in HAR:
            continue
        if LETTER.match(c):
            letters.append(c)
            idx.append(i)
    s = ''.join(letters)
    kill = set()
    for m in HON.finditer(s):
        kill.update(range(m.start(), m.end()))
    if kill:
        keep = [i for i in range(len(s)) if i not in kill]
        s = ''.join(s[i] for i in keep)
        idx = [idx[i] for i in keep]
    return s, idx, t


def main():
    dry = '--dry' in sys.argv
    pages = sorted(int(os.path.basename(p)[:-5]) for p in glob.glob('/tmp/hw/pages/1284/*.json'))
    chunks, owners, texts, pnum = [], [], [], []
    for p in pages:
        raw = json.load(open(f'/tmp/hw/pages/1284/{p}.json')).get('text', '')
        s, idx, t = prepare(raw)
        chunks.append(s)
        owners.append(idx)
        texts.append(t)
        pnum.append(p)
    big = '|'.join(chunks)
    offs, pos = [], 0
    for c in chunks:
        offs.append(pos)
        pos += len(c) + 1
    print('pages', len(pages), 'skeleton', len(big))

    widx = {}
    for m in re.finditer(r'\S+', big):
        widx.setdefault(m.group(), []).append(m.start())

    def find(tgt):
        words = tgt.split()
        best = None
        for w in words:
            p = widx.get(w)
            if p and (best is None or len(p) < len(best[1])):
                best = (w, p)
        if best is None:
            return big.find(tgt)
        w, ps = best
        off = tgt.find(w)
        for q in ps:
            st = q - off
            if st >= 0 and big.startswith(tgt, st):
                return st
        return -1

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, matn_plain from hadiths where coll='bukhari' order by rowid").fetchall()
    got = {}
    miss = 0
    for hid, plain in rows:
        tgt = prepare(plain or '')[0].strip()
        if not tgt:
            miss += 1
            continue
        j = find(tgt)
        if j < 0:
            miss += 1
            continue
        lo, hi = 0, len(offs) - 1
        while lo < hi:
            mid = (lo + hi + 1) // 2
            if offs[mid] <= j:
                lo = mid
            else:
                hi = mid - 1
        k = lo
        local = j - offs[k]
        idx = owners[k]
        got[hid] = (texts[k][idx[local]:idx[local + len(tgt) - 1] + 1], pnum[k])
    print(f'bukhari rows {len(rows)}: matched {len(got)}, unmatched {miss}')
    if dry:
        return
    db.execute("""CREATE TABLE IF NOT EXISTS tashkeel(
        hadith_id TEXT PRIMARY KEY, coll TEXT, matn TEXT, src TEXT, ref TEXT)""")
    db.executemany("INSERT OR REPLACE INTO tashkeel VALUES(?,?,?,?,?)",
                   [(h, 'bukhari', m, SRC, f'ص {p}') for h, (m, p) in got.items()])
    db.commit()
    print('tashkeel by collection:', db.execute("select coll,count(*) from tashkeel group by coll").fetchall())


main()
