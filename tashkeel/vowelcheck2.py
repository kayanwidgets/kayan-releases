#!/usr/bin/env python3
"""Do two fully-vowelized sources carry the same harakat on the same matn?

A: sunnah.com Bukhari Arabic (standard numbering).
B: the Dar al-Ta'sil pages downloaded from turath book 1284.

Comparison is at the level of a *unit*: one letter plus the harakat printed on
it. Conventions that are not vowels are removed first - punctuation, digits,
quotes, the honourific glyphs and their spelled-out forms, the alef variants -
and the lam-alef ligature is merged, because the two prints write it in the
opposite order (لَا vs لاَ) while the fatha belongs to the same ligature.

Prints the share of matns whose units are identical, and the worst cases.
"""
import glob, json, os, re, sqlite3, difflib, collections

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')


def prepare(text):
    """-> (skeleton letters without harakat, map skeleton->original index)"""
    t = TAG.sub('', text)
    t = FOOT.sub(' ', t)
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
    s2 = ''.join(c for i, c in enumerate(s) if i not in kill)
    idx2 = [i for i, _ in enumerate(s) if i not in kill]
    # collapse spaces (we do not keep spaces at all: letters only)
    return s2, [idx[i] for i in idx2]


def units_of(text):
    """[(letter, harakat)] with lam-alef merged, honourifics dropped."""
    t = TAG.sub('', text)
    t = FOOT.sub(' ', t)
    t = t.translate(TRANS)
    seq = []
    for ch in t:
        if ch in HAR:
            if seq:
                seq[-1][1] += ch
            continue
        if LETTER.match(ch):
            seq.append([ch, ''])
    s = ''.join(c for c, _ in seq)
    kill = set()
    for m in HON.finditer(s):
        kill.update(range(m.start(), m.end()))
    seq = [u for i, u in enumerate(seq) if i not in kill]
    out = []
    for u in seq:
        if out and out[-1][0] == 'ل' and u[0] == 'ا':
            out[-1] = ['لا', out[-1][1] + u[1]]
        else:
            out.append(u)
    return [(c, ''.join(sorted(h))) for c, h in out]


def main():
    # A: sunnah.com, per number
    d = json.load(open('/tmp/buk.min.json'))
    sunnah = {}
    for h in d['hadiths']:
        t = (h.get('text') or '').strip()
        if t:
            sunnah.setdefault(str(h.get('hadithnumber')), []).append((t,) + prepare(t))

    # B: one big skeleton over the Dar al-Ta'sil pages
    chunks, owners, texts = [], [], []
    for p in sorted(int(os.path.basename(x)[:-5]) for x in glob.glob('/workspace/hadith/work/pages/1284/*.json')):
        t = json.load(open(f'/workspace/hadith/work/pages/1284/{p}.json')).get('text', '')
        s, idx = prepare(t)
        texts.append(t)
        chunks.append(s)
        owners.append(idx)
    big = '|'.join(chunks)
    offs, pos = [], 0
    for c in chunks:
        offs.append(pos)
        pos += len(c) + 1
    print('pages', len(chunks), 'sunnah numbers', len(sunnah))

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, ref_number, matn_plain from hadiths where coll='bukhari' and ref_number is not null").fetchall()
    both = same = 0
    ratios = []
    worst = []
    for hid, num, plain in rows:
        tgt, _ = prepare(plain or '')
        if not tgt:
            continue
        a = None
        for (t, s, idx) in sunnah.get(str(num), []):
            j = s.find(tgt)
            if j >= 0:
                a = t[idx[j]:idx[j + len(tgt) - 1] + 1]
                break
        if not a:
            continue
        j = big.find(tgt)
        if j < 0:
            continue
        k = 0
        for q in range(len(offs) - 1, -1, -1):
            if j >= offs[q]:
                k = q
                break
        local = j - offs[k]
        idx = owners[k]
        b = texts[k][idx[local]:idx[local + len(tgt) - 1] + 1]
        both += 1
        ua, ub = units_of(a), units_of(b)
        if ua == ub:
            same += 1
            ratios.append(1.0)
            continue
        # the app's matn sometimes carries part of the isnad, so the two cuts
        # need not cover the same span; score the units of the sunnah cut only
        sm = difflib.SequenceMatcher(None, ua, ub, autojunk=False)
        exact = 0
        for tag, i1, i2, j1, j2 in sm.get_opcodes():
            if tag == 'equal':
                exact += i2 - i1
        r = exact / max(1, len(ua))
        ratios.append(r)
        if r >= 0.999:
            same += 1
        elif r < 0.95 and len(worst) < 4:
            worst.append((hid, round(r, 3), ''.join(c + h for c, h in ua)[:110], ''.join(c + h for c, h in ub)[:110]))
    print(f'matns cut by both sources: {both}')
    print(f'  identical harakat: {same} ({same*100//max(1,both)}%)')
    if ratios:
        print('  >=0.98:', sum(1 for r in ratios if r >= 0.98), ' mean', round(sum(ratios)/len(ratios), 3))
    for hid, r, a, b in worst:
        print('--', hid, r)
        print('   sunnah:', a)
        print('   tasil :', b)


main()
