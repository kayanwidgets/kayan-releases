"""Match the shipped Bukhari rows against the Sultanite print pages cached in
pages/1681/, one row at a time, and count the outcomes.

usage: python3 collate.py [--verbose N]
"""
import glob
import json
import os
import re
import sqlite3
import sys

PAGES = 'pages/1681'
DB = '../app/src/main/assets/hadith.db'
AR = str.maketrans('٠١٢٣٤٥٦٧٨٩', '0123456789')
HARAKAT = re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
SYMS = {'ﷺ': 'صلى الله عليه وسلم', '﵁': 'رضي الله عنه', '﵂': 'رضي الله عنها',
        '﵄': 'رضي الله عنهما', '﵃': 'رضي الله عنها'}


def norm(s):
    s = s or ''
    for k, v in SYMS.items():
        s = s.replace(k, v)
    s = HARAKAT.sub('', s)
    s = s.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
    s = s.replace('ى', 'ي').replace('ة', 'ه')
    s = re.sub(r'[^\u0621-\u064a ]+', ' ', s)
    return re.sub(r'\s+', ' ', s).strip()


def load_print():
    """number -> text, built from the cached pages in page order."""
    files = sorted(glob.glob(PAGES + '/*.json'), key=lambda p: int(os.path.basename(p)[:-5]))
    blocks = {}
    cur = None
    for f in files:
        try:
            t = json.load(open(f))['text']
        except Exception:
            continue
        # strip page numbers like ⦗٦٤⦘
        t = re.sub(r'⦗[٠-٩0-9]+⦘', ' ', t)
        for line in t.split('\n'):
            m = re.match(r'\s*([٠-٩0-9]{1,4})\s*[-–]\s*(.*)', line)
            if m:
                n = int(m.group(1).translate(AR))
                if 1 <= n <= 7563:
                    cur = n
                    blocks.setdefault(n, []).append(m.group(2))
                    continue
            if cur is not None:
                blocks[cur].append(line)
    return {n: norm(' '.join(v)) for n, v in blocks.items()}, len(files)


def main():
    verbose = 0
    if '--verbose' in sys.argv:
        verbose = int(sys.argv[sys.argv.index('--verbose') + 1])
    printed, npages = load_print()
    print(f'pages cached: {npages}   hadith blocks recovered: {len(printed)}')
    db = sqlite3.connect(DB)
    rows = db.execute("SELECT id, number, text FROM hadiths WHERE coll='bukhari' ORDER BY number").fetchall()
    exact = punct = excerpt = mismatch = missing = 0
    samples = {'punct': [], 'excerpt': [], 'mismatch': []}
    for rid, num, text in rows:
        p = printed.get(num)
        if not p:
            missing += 1
            continue
        d = norm(text)
        if d == p:
            exact += 1
        elif re.sub(' ', '', d) == re.sub(' ', '', p):
            punct += 1
            if len(samples['punct']) < verbose:
                samples['punct'].append((rid, num))
        elif d and d in p:
            excerpt += 1
            if len(samples['excerpt']) < verbose:
                samples['excerpt'].append((rid, num, len(d), len(p)))
        else:
            mismatch += 1
            if len(samples['mismatch']) < verbose:
                samples['mismatch'].append((rid, num, d[:80], p[:80]))
    total = len(rows)
    print(f'rows {total}: exact {exact}  punctuation-only {punct}  excerpt-in-block {excerpt}  mismatch {mismatch}  page-not-cached-yet {missing}')
    for k, v in samples.items():
        for item in v:
            print(' ', k, item)


if __name__ == '__main__':
    main()
