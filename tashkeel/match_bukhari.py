#!/usr/bin/env python3
"""Match every Muslim row's matn against the fully vowelized sunnah.com Arabic
(edition ara-muslim of fawazahmed0/hadith-api, which mirrors sunnah.com) and
cut the vowelized span out.

Normalisation is symmetric: harakat, punctuation and digits are dropped, alef/
ya/ta-marbuta unified. The source writes the honourifics out in full while our
rows carry the single glyphs (ﷺ, ﵁), so the spelled-out honourifics are dropped
from the source too - otherwise a row can never line up.

A row is used only when its whole matn is found; anything else stays as it is
and is counted.

Writes work/tashkeel_bukhari_sunnah.json.
"""
import json, re, sqlite3, collections

HAR = '\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0670\u0640'
TRANS = str.maketrans({'أ': 'ا', 'إ': 'ا', 'آ': 'ا', 'ٱ': 'ا', 'ى': 'ي', 'ة': 'ه', 'ؤ': 'و', 'ئ': 'ي'})
HON = re.compile(r'(صلي الله عليه واله وسلم|صلي الله عليه وسلم|صلي الله عليه واله وصحبه وسلم|'
                 r'عليه الصلاه والسلام|عليه السلام|'
                 r'رضي الله عنهما|رضي الله عنهم|رضي الله عنها|رضي الله عنه|'
                 r'صلي الله عليه)')


def skel_with_index(text, drop_honorifics=False):
    out, idx = [], []
    for i, ch in enumerate(text):
        if ch in HAR:
            continue
        ch = ch.translate(TRANS)
        if ('\u0621' <= ch <= '\u064A') or ch == ' ':
            out.append(ch)
            idx.append(i)
    sk = ''.join(out)
    if drop_honorifics:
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
    # collapse whitespace, keeping the index of the first char of each run
    sk3, idx3 = [], []
    prev_space = True
    for ch, oi in zip(sk, idx):
        if ch == ' ':
            if prev_space:
                continue
            prev_space = True
        else:
            prev_space = False
        sk3.append(ch)
        idx3.append(oi)
    return ''.join(sk3).strip(), idx3


def norm_target(s):
    sk, _ = skel_with_index(s or '')
    return sk


def main():
    d = json.load(open('/tmp/buk.min.json'))
    texts = []
    for h in d['hadiths']:
        t = (h.get('text') or '').strip()
        if t:
            texts.append((h.get('hadithnumber'), h.get('arabicnumber'), t))
    chunks, owners = [], []
    for ti, (num, arab, t) in enumerate(texts):
        sk, idx = skel_with_index(t, drop_honorifics=True)
        chunks.append(sk)
        owners.append(idx)
    big = '|'.join(chunks)
    offs, pos = [], 0
    for c in chunks:
        offs.append(pos)
        pos += len(c) + 1
    print('source texts', len(texts), 'skeleton chars', len(big))

    db = sqlite3.connect('/workspace/hadith/work/hadith.db')
    rows = db.execute("select id, kitab_n, matn_plain, matn from hadiths where coll='bukhari' order by rowid").fetchall()
    out, miss = {}, []
    for hid, kitab, plain, matn in rows:
        tgt = norm_target(plain or matn)
        if not tgt:
            miss.append(hid)
            continue
        j = big.find(tgt)
        if j < 0:
            miss.append(hid)
            continue
        lo, hi = 0, len(offs) - 1
        while lo < hi:
            mid = (lo + hi + 1) // 2
            if offs[mid] <= j:
                lo = mid
            else:
                hi = mid - 1
        ti = lo
        local = j - offs[ti]
        idx = owners[ti]
        a, b = idx[local], idx[local + len(tgt) - 1] + 1
        out[hid] = {'matn': texts[ti][2][a:b].strip(), 'ref': texts[ti][0],
                    'arabic': texts[ti][1], 'book': kitab}
    json.dump(out, open('/workspace/hadith/work/tashkeel_bukhari_sunnah.json', 'w'), ensure_ascii=False)
    print(f'muslim rows {len(rows)}: matched {len(out)}, unmatched {len(miss)}')
    for hid in ['muslim:1', 'muslim:100', 'muslim:2000', 'muslim:5000', 'muslim:7000']:
        if hid in out:
            print(hid, 'sunnah ref', out[hid]['ref'], '|', out[hid]['matn'][:130])
    tot, got = collections.Counter(), collections.Counter()
    for hid, kitab, plain, matn in rows:
        tot[kitab] += 1
        if hid in out:
            got[kitab] += 1
    print('weakest books (kitab, matched, total):',
          sorted(((k, got[k], tot[k]) for k in tot), key=lambda x: (x[1] / x[2]))[:6])


main()
