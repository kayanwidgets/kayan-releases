#!/usr/bin/env python3
"""Vowelize the isnad too, where the printed page carries it cleanly.

For a row whose matn was cut from the Dar al-Ta'sil pages, this looks for the
row's isnad immediately before the matn on the page. If the page's text just
before the matn ends with the row's own isnad, the whole hadith (isnad + matn)
is cut from the page and written to text_tashkeel - so the screen is not half
vowelized. Where the page inserts an editorial note between the isnad and the
matn, the row is left as it is and counted: a note is not part of the hadith.

Every write is verified: the letters of the new text must equal the letters of
the old text, row by row.
"""
import glob, json, os, re, sqlite3

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')


def prepare(text):
    t = FOOT.sub(' ', TAG.sub('', text))
    letters, idx = [], []
    prev_space = False
    for i, ch in enumerate(t):
        c = ch.translate(TRANS)
        if c in HAR or ch in HAR:
            continue
        if LETTER.match(c):
            letters.append(c)
            idx.append(i)
            prev_space = False
        elif c == ' ':
            if prev_space:
                continue
            letters.append(' ')
            idx.append(i)
            prev_space = True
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
    pages = sorted(int(os.path.basename(p)[:-5]) for p in glob.glob('/tmp/hw/pages/1284/*.json'))
    chunks, owners, texts = [], [], []
    for p in pages:
        raw = json.load(open(f'/tmp/hw/pages/1284/{p}.json')).get('text', '')
        s, idx, t = prepare(raw)
        chunks.append(s)
        owners.append(idx)
        texts.append(t)
    big = '|'.join(chunks)
    offs, pos = [], 0
    for c in chunks:
        offs.append(pos)
        pos += len(c) + 1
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
            return -1
        w, ps = best
        off = tgt.find(w)
        for q in ps:
            st = q - off
            if st >= 0 and big.startswith(tgt, st):
                return st
        return -1

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("""select h.id, h.text, h.matn_plain from tashkeel t join hadiths h on h.id=t.hadith_id
                         where t.src like '%التأصيل%'""").fetchall()
    done = skipped = verified_fail = 0
    upd = []
    for hid, text, plain in rows:
        t, _, _ = prepare(text or "")
        m, _, _ = prepare(plain or "")
        if not t or not m:
            skipped += 1
            continue
        i = t.find(m)
        if i < 0:
            skipped += 1
            continue
        isnad = t[:i].strip()
        j = find(m)
        if j < 0:
            skipped += 1
            continue
        if isnad:
            if not big[:j].rstrip().endswith(isnad):
                skipped += 1
                continue
            start_skel = j - len(isnad)
        else:
            start_skel = j
        # map skeleton positions back to the page text
        lo, hi = 0, len(offs) - 1
        while lo < hi:
            mid = (lo + hi + 1) // 2
            if offs[mid] <= start_skel:
                lo = mid
            else:
                hi = mid - 1
        k = lo
        idx = owners[k]
        a = idx[start_skel - offs[k]]
        lo2, hi2 = 0, len(offs) - 1
        end_skel = j + len(m) - 1
        while lo2 < hi2:
            mid = (lo2 + hi2 + 1) // 2
            if offs[mid] <= end_skel:
                lo2 = mid
            else:
                hi2 = mid - 1
        k2 = lo2
        b = owners[k2][end_skel - offs[k2]] + 1
        if k != k2:
            skipped += 1
            continue
        cut = texts[k][a:b]
        # the row's text may run on after the matn; keep that tail
        cut_skel = prepare(cut)[0]
        n = len(cut_skel)
        t_skel, t_idx, _ = prepare(text or '')
        if not t_skel.startswith(cut_skel):
            verified_fail += 1
            continue
        end_orig = t_idx[n - 1] + 1 if n else 0
        new_text = cut + (text or '')[end_orig:]
        if prepare(new_text)[0].replace(' ', '') != t.replace(' ', ''):
            verified_fail += 1
            continue
        upd.append((new_text, hid))
        done += 1
    db.executemany("UPDATE hadiths SET text_tashkeel=? WHERE id=?", upd)
    db.commit()
    print(f'whole hadith vowelized {done}, left alone {skipped}, failed letter check {verified_fail}')
    print('rows with text_tashkeel:', db.execute("select count(*) from hadiths where text_tashkeel is not null").fetchone()[0])


main()
