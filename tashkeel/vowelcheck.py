#!/usr/bin/env python3
"""Do two fully-vowelized sources carry the same harakat on the same matn?

Compares sunnah.com Bukhari against the Dar al-Ta'sil pages, letter by letter,
after canonicalising the things that are conventions rather than vowels:
  - punctuation, digits, quotes and the honourific glyphs are dropped
  - alef/ya/ta-marbuta unified
  - the lam-alef ligature is merged into one unit, because the two prints write
    it in the opposite order (لَا vs لاَ) - the fatha is on the same ligature
  - every remaining letter becomes a unit carrying the harakat printed on it
Two units agree when the letter and its harakat are the same. The result is the
share of matns where the two prints put identical vowels on identical letters.
"""
import glob, json, os, re, sqlite3, difflib

HAR = set('\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670')
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')
LETTER = re.compile('[\u0621-\u064A]')


def units(text, drop_hon=True):
    """[(letter, harakat-in-order), ...] with lam-alef merged."""
    t = TAG.sub('', text)
    t = FOOT.sub(' ', t)
    t = t.translate(TRANS)
    # walk chars, collect letter + following harakat
    seq = []
    pend = []
    for ch in t:
        if ch in HAR:
            if seq:
                seq[-1][1] += ch
            continue
        if LETTER.match(ch):
            seq.append([ch, ''])
        # everything else (punct, digits, latin, glyphs) ignored
    if drop_hon:
        # drop honourific words by looking at the unvowelled run
        s = ''.join(c for c, _ in seq)
        kill = set()
        for m in HON.finditer(s):
            kill.update(range(m.start(), m.end()))
        seq = [u for i, u in enumerate(seq) if i not in kill]
    # merge lam + alef into one unit
    out = []
    for u in seq:
        if out and out[-1][0] == 'ل' and u[0] == 'ا':
            out[-1] = ['لا', out[-1][1] + u[1]]
        else:
            out.append(u)
    # canonical haraka order: fatha/damma/kasra then shadda then sukun
    def canon(h):
        return ''.join(sorted(h))
    return [(c, canon(h)) for c, h in out]


def cut_from(text, target_skel):
    """target_skel: list of (letter, harakat) from the app's unvocalized matn."""
    plain = ''.join(c for c, _ in target_skel)
    # locate the matn in the source using the unvocalized letters only
    src_letters = []
    idx = []
    t = TAG.sub('', text)
    t = FOOT.sub(' ', t)
    for i, ch in enumerate(t):
        ch2 = ch.translate(TRANS)
        if ch2 in HAR or ch in HAR:
            continue
        if LETTER.match(ch2):
            src_letters.append(ch2)
            idx.append(i)
    src = ''.join(src_letters)
    # honourific-insensitive search: drop them from both
    kill = set()
    for m in HON.finditer(src):
        kill.update(range(m.start(), m.end()))
    src2 = ''.join(c for i, c in enumerate(src) if i not in kill)
    pos2 = [i for i in range(len(src)) if i not in kill]
    j = src2.find(plain)
    if j < 0:
        return None
    a = idx[pos2[j]]
    b = idx[pos2[j + len(plain) - 1]] + 1
    return t[a:b]


def main():
    d = json.load(open('/tmp/buk.min.json'))
    by_num = {}
    for h in d['hadiths']:
        t = (h.get('text') or '').strip()
        if t:
            by_num.setdefault(str(h.get('hadithnumber')), []).append(t)
    pages = {}
    for p in glob.glob('/workspace/hadith/work/pages/1284/*.json'):
        pages[int(os.path.basename(p)[:-5])] = json.load(open(p)).get('text', '')
    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, ref_number, matn_plain from hadiths where coll='bukhari' and ref_number is not null").fetchall()
    both = same = 0
    ratios = []
    bad = []
    for hid, num, plain in rows:
        tgt = units(plain or '')
        if not tgt:
            continue
        a = None
        for t in by_num.get(str(num), []):
            a = cut_from(t, tgt)
            if a:
                break
        if not a:
            continue
        b = None
        for p, txt in pages.items():
            b = cut_from(txt, tgt)
            if b:
                break
        if not b:
            continue
        both += 1
        ua, ub = units(a), units(b)
        if ua == ub:
            same += 1
            ratios.append(1.0)
        else:
            r = difflib.SequenceMatcher(None, ua, ub).ratio()
            ratios.append(r)
            if r < 0.9 and len(bad) < 3:
                bad.append((hid, r, ''.join(c + h for c, h in ua)[:120], ''.join(c + h for c, h in ub)[:120]))
    import statistics
    print(f'matns cut by both sources: {both}')
    print(f'  identical harakat: {same} ({same*100//max(1,both)}%)')
    if ratios:
        print(f'  mean similarity: {statistics.mean(ratios):.3f}; >=0.98: {sum(1 for r in ratios if r>=0.98)}')
    for hid, r, a, b in bad:
        print('--', hid, round(r, 3))
        print('   sunnah:', a)
        print('   tasil :', b)


main()
