#!/usr/bin/env python3
"""Vowelize the WHOLE hadith, isnad included, from the row's own source.

Each row's tashkeel entry names the edition its matn came from. This script goes
back to that same source and cuts the row's entire text (isnad + matn) out of
it, so the screen is not half vowelized.

Sources, keyed by the value in tashkeel.src:
  - the Dar al-Ta'sil page files (Bukhari)
  - the sunnah.com Bukhari and Muslim texts

A row is written to `text_tashkeel` only if the letters of the new text are
identical to the letters of the old one, checked row by row. Anything else is
left alone and counted.

usage: splice_full.py
"""
import glob, json, os, re, sqlite3

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')


def prepare(text, drop_hon=True):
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
    if drop_hon:
        kill = set()
        for m in HON.finditer(s):
            kill.update(range(m.start(), m.end()))
        if kill:
            keep = [i for i in range(len(s)) if i not in kill]
            s = ''.join(s[i] for i in keep)
            idx = [idx[i] for i in keep]
    return s, idx, t


class Source:
    def __init__(self, name, texts):
        self.name = name
        chunks, owners, raw = [], [], []
        for t in texts:
            s, idx, plain = prepare(t)
            chunks.append(s)
            owners.append(idx)
            raw.append(plain)
        self.big = '|'.join(chunks)
        self.owners = owners
        self.raw = raw
        offs, pos = [], 0
        for c in chunks:
            offs.append(pos)
            pos += len(c) + 1
        self.offs = offs
        self.widx = {}
        for m in re.finditer(r'\S+', self.big):
            self.widx.setdefault(m.group(), []).append(m.start())

    def find(self, tgt):
        words = tgt.split()
        best = None
        for w in words:
            p = self.widx.get(w)
            if p and (best is None or len(p) < len(best[1])):
                best = (w, p)
        if best is None:
            return -1
        w, ps = best
        off = tgt.find(w)
        for q in ps:
            st = q - off
            if st >= 0 and self.big.startswith(tgt, st):
                return st
        return -1

    def cut(self, tgt):
        j = self.find(tgt)
        if j < 0:
            return None
        lo, hi = 0, len(self.offs) - 1
        while lo < hi:
            mid = (lo + hi + 1) // 2
            if self.offs[mid] <= j:
                lo = mid
            else:
                hi = mid - 1
        k = lo
        local = j - self.offs[k]
        idx = self.owners[k]
        return self.raw[k][idx[local]:idx[local + len(tgt) - 1] + 1]


def main():
    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    db.execute("ALTER TABLE hadiths ADD COLUMN text_tashkeel TEXT" if 'text_tashkeel' not in
               [r[1] for r in db.execute("PRAGMA table_info(hadiths)")] else "SELECT 1")

    tasil = []
    for p in sorted(glob.glob('/tmp/hw/pages/1284/*.json')):
        tasil.append(json.load(open(p)).get('text', ''))
    src_tasil = Source('tasil', tasil)
    print('tasil pages', len(tasil))

    buk = Source('sunnah-bukhari', [h.get('text') or '' for h in json.load(open('/tmp/buk.min.json'))['hadiths']])
    mus = Source('sunnah-muslim', [h.get('text') or '' for h in json.load(open('/tmp/mus.min.json'))['hadiths']])
    print('sunnah bukhari', len(buk.raw), 'muslim', len(mus.raw))

    rows = db.execute("""select h.id, h.text, t.src from tashkeel t join hadiths h on h.id=t.hadith_id""").fetchall()
    by_src = {'tasil': src_tasil, 'buk': buk, 'mus': mus}
    upd = []
    counts = {'tasil': 0, 'buk': 0, 'mus': 0, 'no_span': 0, 'letters_differ': 0}
    for hid, text, src in rows:
        if not text:
            continue
        if 'التأصيل' in src:
            s = by_src['tasil']
            key = 'tasil'
        elif 'السلطاني' in src:
            s = by_src['buk']
            key = 'buk'
        else:
            s = by_src['mus']
            key = 'mus'
        tgt = prepare(text)[0].strip()
        if not tgt:
            counts['no_span'] += 1
            continue
        cut = s.cut(tgt)
        if not cut:
            counts['no_span'] += 1
            continue
        if prepare(cut)[0].replace(' ', '') != tgt.replace(' ', ''):
            counts['letters_differ'] += 1
            continue
        upd.append((cut, hid))
        counts[key] += 1
    db.executemany("UPDATE hadiths SET text_tashkeel=? WHERE id=?", upd)
    db.commit()
    print('whole-hadith splices:', counts)
    print('rows with text_tashkeel:', db.execute("select count(*) from hadiths where text_tashkeel is not null").fetchone()[0])


main()
