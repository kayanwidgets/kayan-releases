#!/usr/bin/env python3
"""Align عمدة القاري to Bukhari hadiths using 3-word shingles + clustered hits.

The sharh interleaves commentary inside its quotations, so long contiguous runs
of a matn are rare but short runs (2-3 words) survive. Trigrams are indexed,
hits are clustered, and hadiths are assigned in order by an iterative
expected-position fit. Output only; no database writes.
"""
import json, glob, os, re, sqlite3, time, bisect
from array import array
from collections import Counter

PAGES = os.environ.get("PAGES", "/tmp/hw/pages/5756")
DB = "/workspace/hadith/work/hadith.db"
OUT = "/workspace/hadith/work/umdat_match.json"
M = (1 << 61) - 1
B = 1000003
RARE = 2000        # a trigram counts only if it holds a word this rare in the sharh
CLUSTER = 40       # words between hits of one cluster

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
    W = len(words)
    print("stream words", W, "pages", len(fs), f"{time.time()-t0:.1f}s", flush=True)

    c = sqlite3.connect(DB)
    rows = c.execute("select id, number, matn_plain, text_plain from hadiths "
                     "where coll='bukhari' order by number").fetchall()
    hw = [norm(mp or tp).split() for _, _, mp, tp in rows]
    N = len(rows)

    vocab, ids = {}, array("i")
    for w in words:
        i = vocab.get(w)
        if i is None:
            i = len(vocab)
            vocab[w] = i
        ids.append(i)
    df = Counter(ids)
    print("vocab", len(vocab), f"{time.time()-t0:.1f}s", flush=True)

    tgt = {}
    for hi, ws in enumerate(hw):
        hid3 = [vocab.get(w, -1) for w in ws]
        for k in range(len(hid3) - 2):
            a, b, d = hid3[k], hid3[k + 1], hid3[k + 2]
            if a < 0 or b < 0 or d < 0:
                continue
            if min(df[a], df[b], df[d]) > RARE:
                continue
            h = (a * B * B + b * B + d) % M
            tgt.setdefault(h, set()).add(hi)
    print("target trigrams", len(tgt), f"{time.time()-t0:.1f}s", flush=True)

    hits = {}
    for p in range(W - 2):
        h = (ids[p] * B * B + ids[p + 1] * B + ids[p + 2]) % M
        s = tgt.get(h)
        if s is not None:
            for hi in s:
                hits.setdefault(hi, []).append(p)
    print("hadiths with hits", len(hits), f"{time.time()-t0:.1f}s", flush=True)

    clusters = {}
    for hi, ps in hits.items():
        ps.sort()
        cur = [ps[0]]
        for p in ps[1:]:
            if p - cur[-1] <= CLUSTER:
                cur.append(p)
            else:
                clusters.setdefault(hi, []).append(cur)
                cur = [p]
        clusters.setdefault(hi, []).append(cur)
    need = {hi: (3 if len(hw[hi]) >= 15 else 2) for hi in clusters}
    print("hadiths with a cluster", sum(1 for hi, cl in clusters.items()
          if any(len(x) >= need[hi] for x in cl)), f"{time.time()-t0:.1f}s", flush=True)

    # weighted longest increasing subsequence over candidate positions:
    # maximise total cluster support while keeping anchors in hadith order
    pts = []   # (hi, pos, weight)
    for hi in range(N):
        cls = [cl for cl in clusters.get(hi, []) if len(cl) >= need[hi]]
        cls.sort(key=lambda cl: -len(cl))
        for cl in cls[:5]:
            pts.append((hi, cl[0], len(cl)))
    print("candidate points", len(pts), f"{time.time()-t0:.1f}s", flush=True)

    positions = sorted({p for _, p, _ in pts})
    idx = {p: i + 1 for i, p in enumerate(positions)}
    K = len(positions)
    tree = [(0, -1)] * (K + 1)
    def q(i):
        b = (0, -1)
        while i > 0:
            if tree[i][0] > b[0]:
                b = tree[i]
            i -= i & -i
        return b
    def upd(i, v):
        while i <= K:
            if v[0] > tree[i][0]:
                tree[i] = v
            i += i & -i
    val_at = [0] * len(pts)
    parent = [-1] * len(pts)
    best_i = -1
    for k, (hi, p, w) in enumerate(pts):
        i = idx[p]
        prev_val, prev_k = q(i - 1)
        v = prev_val + w
        val_at[k] = v
        parent[k] = prev_k
        upd(i, (v, k))
        if best_i < 0 or v > val_at[best_i]:
            best_i = k
    chain = []
    k = best_i
    while k >= 0:
        chain.append((pts[k][0], pts[k][1]))
        k = parent[k]
    chain.reverse()
    anchors = dict(chain)
    print("anchored", len(anchors), f"{time.time()-t0:.1f}s", flush=True)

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
