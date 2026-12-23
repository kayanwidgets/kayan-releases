#!/usr/bin/env python3
"""Cross-check two independent fully-vowelized sources on the same matn:
  A: sunnah.com Bukhari Arabic (standard numbering 1..7589)
  B: the Dar al-Ta'sil pages already downloaded (turath book 1284)
For every Bukhari row where both cut the same matn, compare the harakat.
Prints how many agree exactly and shows the first few disagreements.
"""
import glob, json, os, re, sqlite3

HAR = '\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640'
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')
FOOT = re.compile(r'\(\^\s*[٠-٩0-9]+\s*\)')
TAG = re.compile(r'<[^>]+>')


def skel(text, drop_hon=False):
    out, idx = [], []
    for i, ch in enumerate(text):
        if ch in HAR:
            continue
        ch = ch.translate(TRANS)
        if ('\u0621' <= ch <= '\u064A') or ch == ' ':
            out.append(ch)
            idx.append(i)
    sk = ''.join(out)
    if drop_hon:
        kill = set()
        for m in HON.finditer(sk):
            kill.update(range(m.start(), m.end()))
        sk2, idx2 = [], []
        for k, (ch, oi) in enumerate(zip(sk, idx)):
            if k in kill:
                continue
            sk2.append(ch)
            idx2.append(oi)
        sk, idx = ''.join(sk2), idx2
    sk3, idx3, prev = [], [], True
    for ch, oi in zip(sk, idx):
        if ch == ' ':
            if prev:
                continue
            prev = True
        else:
            prev = False
        sk3.append(ch)
        idx3.append(oi)
    return ''.join(sk3).strip(), idx3


def cut_from(text, target):
    sk, idx = skel(text, drop_hon=True)
    j = sk.find(target)
    if j < 0:
        return None
    return text[idx[j]:idx[j + len(target) - 1] + 1]


def squash(s):
    return re.sub(r'\s+', ' ', s).strip()


def main():
    d = json.load(open('/tmp/buk.min.json'))
    by_num = {}
    for h in d['hadiths']:
        t = (h.get('text') or '').strip()
        if t:
            by_num.setdefault(str(h.get('hadithnumber')), []).append(t)

    pages = {}
    for p in glob.glob('/workspace/hadith/work/pages/1284/*.json'):
        t = json.load(open(p)).get('text', '')
        pages[int(os.path.basename(p)[:-5])] = FOOT.sub(' ', TAG.sub('', t))
    prepped = [(p, skel(t, drop_hon=True)) for p, t in pages.items()]
    print('dar al-tasil pages loaded', len(prepped))

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, ref_number, matn_plain from hadiths where coll='bukhari' and ref_number is not null").fetchall()
    both = same = diff = 0
    examples = []
    for hid, num, plain in rows:
        tgt, _ = skel(plain or '')
        if not tgt:
            continue
        # A: sunnah.com
        cands = by_num.get(str(num), [])
        a = None
        for t in cands:
            a = cut_from(t, tgt)
            if a:
                break
        if not a:
            continue
        # B: Dar al-Ta'sil page
        b = None
        for p, (sk, idx) in prepped:
            j = sk.find(tgt)
            if j >= 0:
                b = pages[p][idx[j]:idx[j + len(tgt) - 1] + 1]
                break
        if not b:
            continue
        both += 1
        if squash(a) == squash(b):
            same += 1
        else:
            diff += 1
            if len(examples) < 4:
                examples.append((hid, squash(a)[:150], squash(b)[:150]))
    print(f'rows where both sources cut the same matn: {both}')
    print(f'  identical: {same} ({same*100//max(1,both)}%), differing: {diff}')
    for hid, a, b in examples:
        print('--', hid)
        print('   sunnah:', a)
        print('   tasil :', b)


main()
