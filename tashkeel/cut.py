#!/usr/bin/env python3
"""Cut the vowelized matn of a hadith out of the Dar al-Ta'sil page text.

Per page: build a skeleton of the page (harakat, punctuation and footnote
markers dropped, alef/ya/ta-marbuta unified) plus a skeleton->original index,
then look the app's normalized matn up in it. A hit must cover the whole matn,
otherwise the row is reported as unmatched and left alone.

usage: cut.py <book> <coll> <limit> [start]
prints coverage and, for the first rows, the cut text.
"""
import json, glob, os, re, sqlite3, sys

HAR = '\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640'
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')


def skel_of(text):
    out = []
    idx = []
    for i, ch in enumerate(text):
        if ch in HAR:
            continue
        ch = ch.translate(TRANS)
        if ('\u0621' <= ch <= '\u064A') or ch == ' ':
            out.append(ch)
            idx.append(i)
    return re.sub(r'\s+', ' ', ''.join(out)), idx


def norm(s):
    return skel_of(s)[0].strip()


def load_pages(book):
    pages = {}
    for p in glob.glob(f'/workspace/hadith/work/pages/{book}/*.json'):
        d = json.load(open(p))
        t = TAG.sub('', d.get('text', ''))
        t = FOOT.sub(' ', t)
        pages[int(os.path.basename(p)[:-5])] = t
    return pages


def main():
    book, coll, limit = sys.argv[1], sys.argv[2], int(sys.argv[3])
    start = int(sys.argv[4]) if len(sys.argv) > 4 else 1
    pages = load_pages(book)
    prepped = {p: skel_of(t) for p, t in pages.items()}
    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, ref_number, matn_plain, matn from hadiths where coll=? and ref_number>=? order by ref_number limit ?",
                      (coll, start, limit)).fetchall()
    hit = miss = 0
    shown = 0
    for hid, num, plain, matn in rows:
        tgt = norm(plain or matn or '')
        if not tgt:
            miss += 1
            continue
        found = None
        for p, (sk, idx) in prepped.items():
            j = sk.find(tgt)
            if j >= 0:
                found = (p, idx[j], idx[j + len(tgt) - 1] + 1)
                break
        if not found:
            miss += 1
            continue
        hit += 1
        p, a, b = found
        cut = pages[p][a:b]
        if shown < 3:
            print(f'{hid} p{p}: {cut[:200]}')
            shown += 1
    print(f'{coll} {start}..{start+limit-1}: matched {hit}, unmatched {miss} (pages loaded {len(pages)})')


main()
