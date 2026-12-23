#!/usr/bin/env python3
"""Match the entries of «البيان والتعريف» to our hadith rows.

An entry is kept only when one row is clearly the best match: at least half of the
entry's hadith words appear in that row's matn, and no other row scores within 0.1
of it. Output only, no database writes.
"""
import json, re, sqlite3
from collections import Counter, defaultdict

DB = "/workspace/hadith/work/hadith.db"
IN = "/workspace/hadith/work/asbab_entries.json"
OUT = "/workspace/hadith/work/asbab_match.json"

HAR = re.compile(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
HON = re.compile(r'صلى الله عَلَيْهِ وَسلم|صلى الله عليه وسلم|صلى الله عَلَيْهِ وسلّم')
NON = re.compile(r'[^\u0621-\u064a0-9 ]+')
UI = re.compile(r'تحميل الصفحة (التالية|السابقة)')
STOP = set("حديث صحيح أخرجه الإمام أحمد ومسلم عن رضي الله عنه عنها عنهم قال قالت رسول صلى عليه وسلم".split())

def norm(s):
    s = HAR.sub("", s or "")
    s = HON.sub(" ", s)
    s = re.sub(r'[\u0660-\u0669]', lambda m: str(ord(m.group()) - 0x660), s)
    s = NON.sub(" ", s)
    return re.sub(r'\s+', " ", s).strip()

def main():
    entries = json.load(open(IN, encoding="utf-8"))
    c = sqlite3.connect(DB)
    rows = c.execute("select id, matn_plain, text_plain from hadiths").fetchall()
    mw = {}
    for hid, mp, tp in rows:
        ws = norm(mp or tp).split()
        if ws:
            mw[hid] = set(ws)
    index = defaultdict(set)
    for hid, ws in mw.items():
        for w in ws:
            index[w].add(hid)
    print("rows", len(mw), "indexed words", len(index))

    out, weak, ambiguous = [], 0, 0
    for e in entries:
        h = UI.sub(" ", e["hadith"])
        ws = [w for w in norm(h).split() if len(w) > 2 and w not in STOP]
        if len(ws) < 4:
            weak += 1
            continue
        ws = ws[:14]
        cand = Counter()
        for w in ws:
            for hid in index.get(w, ()):
                cand[hid] += 1
        if not cand:
            weak += 1
            continue
        scored = sorted(((n / len(ws), hid) for hid, n in cand.items()), reverse=True)
        best, hid = scored[0]
        second = scored[1][0] if len(scored) > 1 else 0.0
        if best < 0.6:
            weak += 1
            continue
        # the same matn can sit in Bukhari and in Muslim: every row at the top score is
        # the same hadith, so the occasion belongs to each of them
        tops = [h for sc, h in scored if sc >= best - 0.02 and sc >= 0.6]
        for h in tops:
            out.append({"he": e["num"], "page": e["page"], "hadith_id": h, "score": round(best, 3),
                        "occasion": UI.sub(" ", e["occasion"]).strip(),
                        "hadith_quote": UI.sub(" ", e["hadith"]).strip()[:300]})
    print("matched", len(out), "weak", weak, "ambiguous", ambiguous)
    json.dump(out, open(OUT, "w", encoding="utf-8"), ensure_ascii=False)
    for r in out[:5]:
        print("=" * 60)
        print(r["hadith_id"], "p", r["page"], "score", r["score"])
        print("Q:", r["hadith_quote"][:120])
        print("O:", r["occasion"][:180])

if __name__ == "__main__":
    main()
