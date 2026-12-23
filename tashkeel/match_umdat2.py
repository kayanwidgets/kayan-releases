#!/usr/bin/env python3
"""Align عمدة القاري (shamela book 5756 page cache) to Bukhari hadiths.

The sharh explains phrase by phrase, so a matn's words are never contiguous in
it; contiguity matching fails. This scores a window instead: take the rarest
words of a hadith's matn, and look for a window of the stream in which several
of them sit close together. Anchors are then taken in hadith order, each one
after the previous, and each block runs to the next anchor.

Output: /workspace/hadith/work/umdat_match.json  (no database writes)
"""
import json, glob, os, re, sqlite3, sys, time, bisect
from array import array
from collections import Counter

PAGES = os.environ.get("PAGES", "/tmp/hw/pages/5756")
DB = "/workspace/hadith/work/hadith.db"
OUT = "/workspace/hadith/work/umdat_match.json"
MAXDF = 60          # a word this rare in the sharh is a usable marker
NWIN = 150          # half-window, in words

HAR = re.compile(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
HON = re.compile(r'صلى الله عليه وسلم|صلى الله عليه وَسلم|صلى الله عَلَيْهِ وَسلم|صلي الله عليه وسلم')
NON = re.compile(r'[^\u0621-\u064a0-9 ]+')

def norm(s):
    if not s:
        return ""
    s = HAR.sub("", s)
    s = HON.sub(" ", s)
    s = re.sub(r'[\u0660-\u0669]', lambda m: str(ord(m.group()) - 0x660), s)
    s = NON.sub(" ", s)
    return re.sub(r'\s+', " ", s).strip()

def main():
    t0 = time.time()
    fs = sorted((int(os.path.basename(f)[:-5]), f) for f in glob.glob(PAGES + "/*.json"))
    words, page_of = [], []
    for pg, f in fs:
        d = json.load(open(f))
        for w in norm(d["text"]).split():
            words.append(w)
            page_of.append(pg)
    print("stream words", len(words), "pages", len(fs), f"{time.time()-t0:.1f}s", flush=True)

    c = sqlite3.connect(DB)
    rows = c.execute("select id, number, matn_plain, text_plain from hadiths "
                     "where coll='bukhari' order by number").fetchall()
    hw = [norm(mp or tp).split() for _, _, mp, tp in rows]
    print("hadiths", len(rows), flush=True)

    want = set()
    for ws in hw:
        want.update(ws)
    df = Counter()
    for w in words:
        if w in want:
            df[w] += 1
    pos = {}
    for i, w in enumerate(words):
        if w in want and df[w] <= MAXDF:
            pos.setdefault(w, array("i")).append(i)
    print("indexed rare words", len(pos), "positions", sum(len(v) for v in pos.values()),
          f"{time.time()-t0:.1f}s", flush=True)

    cands = []   # per hadith: list of (position, support) candidate anchors
    for hi, ws in enumerate(hw):
        marks = sorted({w for w in ws if w in pos}, key=lambda w: df[w])
        out = []
        if len(marks) >= 3:
            marks = marks[:7]
            need = max(3, int(round(0.6 * len(marks))))
            for anchor_w in marks[:3]:
                for p in pos[anchor_w]:
                    lo, hi_p = p - 250, p + 250
                    support = 0
                    for w in marks:
                        arr = pos[w]
                        k = bisect.bisect_left(arr, lo)
                        if k < len(arr) and arr[k] <= hi_p:
                            support += 1
                    if support >= need:
                        out.append((p, support))
        cands.append(out)
    print("hadiths with candidates", sum(1 for c_ in cands if c_), f"{time.time()-t0:.1f}s", flush=True)

    # iterative monotone assignment: expected position follows the previous round
    N = len(rows)
    W = len(words)
    anchors = {}
    for it in range(6):
        exp = {}
        if not anchors:
            for hi in range(N):
                exp[hi] = W * hi / N
        else:
            ks = sorted(anchors)
            for hi in range(N):
                if hi <= ks[0]:
                    exp[hi] = anchors[ks[0]] * hi / max(1, ks[0]) if ks[0] else 0
                elif hi >= ks[-1]:
                    exp[hi] = anchors[ks[-1]] + (W - anchors[ks[-1]]) * (hi - ks[-1]) / max(1, N - 1 - ks[-1])
                else:
                    k = bisect.bisect_left(ks, hi)
                    a, b = ks[k - 1], ks[k]
                    exp[hi] = anchors[a] + (anchors[b] - anchors[a]) * (hi - a) / (b - a)
        new = {}
        slack = 6000 if it < 2 else (3000 if it < 4 else 1500)
        for hi in range(N):
            best = None
            for p, sup in cands[hi]:
                d = abs(p - exp[hi])
                if d > slack:
                    continue
                key = (sup, -d)
                if best is None or key > best[0]:
                    best = (key, p)
            if best:
                new[hi] = best[1]
        # enforce strict monotonicity by hadith number
        anchors = {}
        prev = -1
        for hi in sorted(new):
            if new[hi] > prev:
                anchors[hi] = new[hi]
                prev = new[hi]
        print("iter", it, "anchored", len(anchors), f"{time.time()-t0:.1f}s", flush=True)

    order = sorted(anchors.items())
    recs = []
    for k, (hi, p) in enumerate(order):
        end = order[k + 1][1] if k + 1 < len(order) else min(W, p + 1500)
        hid, num, mp, tp = rows[hi]
        ws = hw[hi]
        block = words[p:end]
        bset = set(block)
        cover = (sum(1 for w in ws if w in bset) / len(ws)) if ws else 0.0
        recs.append({"hadith_id": hid, "number": num, "anchor_word": p,
                     "page": page_of[p], "words": end - p,
                     "cover": round(cover, 3), "sharh": " ".join(block)})
    json.dump(recs, open(OUT, "w", encoding="utf-8"), ensure_ascii=False)
    cov = sorted(r["cover"] for r in recs)
    print("rows", len(recs), "cover quartiles",
          [cov[int(len(cov) * q)] for q in (0.1, 0.25, 0.5, 0.75, 0.9)] if cov else [],
          f"{time.time()-t0:.1f}s", flush=True)
    for r in recs[:10]:
        print(r["number"], "p", r["page"], "words", r["words"], "cover", r["cover"], r["sharh"][:80])

if __name__ == "__main__":
    main()
