#!/usr/bin/env python3
"""Align عمدة القاري (shamela book 5756, page cache) to Bukhari's hadiths.

Method: index 4-word shingles of every hadith's matn, single pass over the
sharh stream to find where each shingle occurs, then walk the hadiths in
number order and take, for each, the first occurrence after the previous
accepted one. The block for a hadith runs from its anchor to the next
hadith's anchor. Every block is then scored: share of the matn's words that
actually appear inside it, and how early the matn's opening words appear.
Nothing is written to the database here; the output is a JSON report.
"""
import json, glob, os, re, sqlite3, sys, time
from array import array

PAGES = "/tmp/hw/pages/5756"
DB = "/workspace/hadith/work/hadith.db"
OUT = "/workspace/hadith/work/umdat_match.json"
M = (1 << 61) - 1
B = 1000003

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

def build_stream():
    fs = sorted((int(os.path.basename(f)[:-5]), f) for f in glob.glob(PAGES + "/*.json"))
    words, page_of, page_meta = [], [], []
    for pg, f in fs:
        d = json.load(open(f))
        m = json.loads(d["meta"])
        page_meta.append((pg, m.get("vol", ""), m.get("page", "")))
        for w in norm(d["text"]).split():
            words.append(w)
            page_of.append(pg)
    return words, page_of, page_meta

def main():
    t0 = time.time()
    words, page_of, page_meta = build_stream()
    print("stream words", len(words), "pages", len(page_meta), f"{time.time()-t0:.1f}s", flush=True)

    vocab = {}
    ids = array("i")
    for w in words:
        i = vocab.get(w)
        if i is None:
            i = len(vocab)
            vocab[w] = i
        ids.append(i)
    print("vocab", len(vocab), f"{time.time()-t0:.1f}s", flush=True)

    c = sqlite3.connect(DB)
    rows = c.execute("select id, number, matn_plain, text_plain from hadiths "
                     "where coll='bukhari' order by number").fetchall()
    print("hadiths", len(rows), flush=True)

    # target shingles: 4-word hashes -> hadith index (first one wins)
    tgt = {}
    hwords = []
    for hi, (hid, num, mp, tp) in enumerate(rows):
        ws = norm(mp or tp).split()
        hwords.append(ws)
        for k in range(0, max(0, len(ws) - 3)):
            a, b2, c2, d2 = (vocab.get(w, -1) for w in ws[k:k + 4])
            if a < 0 or b2 < 0 or c2 < 0 or d2 < 0:
                continue
            h = (a * B * B * B + b2 * B * B + c2 * B + d2) % M
            if h not in tgt:
                tgt[h] = hi
    print("target shingles", len(tgt), f"{time.time()-t0:.1f}s", flush=True)

    hits = {}  # hadith index -> list of word positions
    n = len(ids)
    for p in range(n - 3):
        h = (ids[p] * B * B * B + ids[p + 1] * B * B + ids[p + 2] * B + ids[p + 3]) % M
        hi = tgt.get(h)
        if hi is not None:
            hits.setdefault(hi, []).append(p)
    print("hadiths with any hit", len(hits), "of", len(rows), f"{time.time()-t0:.1f}s", flush=True)

    # cluster each hadith's hits: a real quote gives several shingles close together
    clusters = {}
    for hi, ps in hits.items():
        ps.sort()
        cur = [ps[0]]
        for p in ps[1:]:
            if p - cur[-1] <= 60:
                cur.append(p)
            else:
                clusters.setdefault(hi, []).append(cur)
                cur = [p]
        clusters.setdefault(hi, []).append(cur)
    # walk in order; a candidate must not jump the pointer further than MAXJUMP
    MAXJUMP = 20000
    anchors = {}
    prev = 0
    for hi in range(len(rows)):
        need = 2 if len(hwords[hi]) >= 12 else 1
        cand = [cl[0] for cl in clusters.get(hi, [])
                if len(cl) >= need and prev <= cl[0] <= prev + MAXJUMP]
        if not cand:
            continue
        p = cand[0]
        anchors[hi] = p
        prev = p
    print("anchored", len(anchors), f"{time.time()-t0:.1f}s", flush=True)

    order = sorted(anchors.items())
    recs = []
    for k, (hi, p) in enumerate(order):
        end = order[k + 1][1] if k + 1 < len(order) else min(len(words), p + 2000)
        hid, num, mp, tp = rows[hi]
        ws = hwords[hi]
        block = words[p:end]
        bset = set(block)
        cover = (sum(1 for w in ws if w in bset) / len(ws)) if ws else 0.0
        # how early does the matn's opening 6 words appear?
        opening = " ".join(ws[:6])
        btxt = " ".join(block)
        pos = btxt.find(opening) if opening else -1
        recs.append({"hadith_id": hid, "number": num, "anchor_word": p,
                     "page": page_of[p], "words": end - p, "cover": round(cover, 3),
                     "opening_at": pos, "sharh": " ".join(words[p:end])})
    json.dump(recs, open(OUT, "w", encoding="utf-8"), ensure_ascii=False)
    good = [r for r in recs if r["cover"] >= 0.6 and 0 <= r["opening_at"] <= 400]
    print("rows", len(recs), "strong", len(good), f"{time.time()-t0:.1f}s", flush=True)
    cov = sorted(r["cover"] for r in recs)
    if cov:
        print("cover quartiles", [cov[int(len(cov) * q)] for q in (0.1, 0.25, 0.5, 0.75, 0.9)], flush=True)

if __name__ == "__main__":
    main()
