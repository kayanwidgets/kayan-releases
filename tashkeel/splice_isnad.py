#!/usr/bin/env python3
"""Vowelize the isnad too, where the printed page carries it cleanly.

The Dar al-Ta'sil pages vowel the whole hadith, but their text stream also
carries the editor's notes inline ("ليس عند الأصيلي…"). So the whole hadith is
cut from the page only when the row's own isnad sits immediately before the
matn with nothing in between; otherwise the row is left as it is and counted.

Spans may cross a page boundary, so the cut is assembled from every page the
span touches, and every write is verified: the letters of the new text must
equal the letters of the old one, row by row.
"""
import glob, html, json, os, re, sqlite3

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')


def prepare(text):
    t = html.unescape(FOOT.sub(' ', TAG.sub('', text)))
    out, idx, prev_space = [], [], False
    for i, ch in enumerate(t):
        c = ch.translate(TRANS)
        if c in HAR or ch in HAR:
            continue
        if LETTER.match(c):
            out.append(c)
            idx.append(i)
            prev_space = False
        elif c == ' ':
            if prev_space:
                continue
            out.append(' ')
            idx.append(i)
            prev_space = True
    s = ''.join(out)
    for m in HON.finditer(s):
        s = s[:m.start()] + ' ' * (m.end() - m.start()) + s[m.end():]
    cs, ci, prev_space = [], [], False
    for ch, i in zip(s, idx):
        if ch == ' ':
            if prev_space:
                continue
            prev_space = True
        else:
            prev_space = False
        cs.append(ch)
        ci.append(i)
    return ''.join(cs).strip(), ci, t


def main():
    pages = sorted(int(os.path.basename(p)[:-5]) for p in glob.glob('/tmp/hw/pages/1284/*.json'))
    chunks, owners, texts = [], [], []
    for p in pages:
        raw = json.load(open(f'/tmp/hw/pages/1284/{p}.json')).get('text', '')
        s, idx, t = prepare(raw)
        chunks.append(s)
        owners.append(idx)
        texts.append(t)
    big = ''.join(chunks)                      # no separator: a hadith may cross a page
    offs, pos = [], 0
    for c in chunks:
        offs.append(pos)
        pos += len(c)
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

    def chunk_of(skel_pos):
        lo, hi = 0, len(offs) - 1
        while lo < hi:
            mid = (lo + hi + 1) // 2
            if offs[mid] <= skel_pos:
                lo = mid
            else:
                hi = mid - 1
        return lo

    def span_text(start_skel, end_skel):
        k1 = chunk_of(start_skel)
        k2 = chunk_of(end_skel)
        a = owners[k1][start_skel - offs[k1]]
        b = owners[k2][end_skel - offs[k2]] + 1
        if k1 == k2:
            return texts[k1][a:b]
        parts = [texts[k1][a:]]
        parts.extend(texts[k1 + 1:k2])
        parts.append(texts[k2][:b])
        return ''.join(parts)

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("""select h.id, h.text, h.matn_plain from tashkeel t join hadiths h on h.id=t.hadith_id
                         where t.src like '%التأصيل%'""").fetchall()
    done = no_isnad = not_found = mismatch = 0
    upd = []
    for hid, text, plain in rows:
        t_skel, t_idx, _ = prepare(text or '')
        m, _, _ = prepare(plain or '')
        if not t_skel or not m:
            not_found += 1
            continue
        i = t_skel.find(m)
        if i < 0:
            not_found += 1
            continue
        isnad = t_skel[:i].strip()
        j = find(m)
        if j < 0:
            not_found += 1
            continue
        if isnad:
            if not big[:j].rstrip().endswith(isnad.rstrip()):
                no_isnad += 1
                continue
            start = j - len(isnad)
        else:
            start = j
        cut = span_text(start, j + len(m) - 1)
        cut_skel = prepare(cut)[0]
        n = len(cut_skel)
        if not t_skel.startswith(cut_skel):
            mismatch += 1
            continue
        end_orig = t_idx[n - 1] + 1 if n else 0
        new_text = cut + (text or '')[end_orig:]
        if prepare(new_text)[0].replace(' ', '') != t_skel.replace(' ', ''):
            mismatch += 1
            continue
        upd.append((new_text, hid))
        done += 1
    db.executemany("UPDATE hadiths SET text_tashkeel=? WHERE id=?", upd)
    db.commit()
    print(f'whole hadith vowelized {done}; isnad interrupted by a note {no_isnad}; '
          f'matn not found {not_found}; failed the letter check {mismatch}')
    print('rows with text_tashkeel:', db.execute("select count(*) from hadiths where text_tashkeel is not null and text_tashkeel<>''").fetchone()[0])


main()
