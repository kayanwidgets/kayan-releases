#!/usr/bin/env python3
"""Print one batch of the benefits still in review, for a human decision.

usage: benefits_review.py [BATCH] [SIZE]
Decisions live in benefits_manual.json: {"<he_id>": {"ok": true|false, "why": "..."}}
"""
import json, os, sqlite3, sys, re

DB = "/workspace/hadith/work/hadith.db"
DEC = "/workspace/hadith/work/benefits_manual.json"

def main():
    batch = int(sys.argv[1]) if len(sys.argv) > 1 else 0
    size = int(sys.argv[2]) if len(sys.argv) > 2 else 20
    decided = {}
    if os.path.exists(DEC):
        decided = json.load(open(DEC, encoding="utf-8"))
    c = sqlite3.connect(DB)
    rows = c.execute("""select e.he_id, e.hadith_id, e.benefits, e.explanation, e.score,
                               h.matn_plain, h.number
                        from extras e join hadiths h on h.id = e.hadith_id
                        where e.status = 'review'
                        order by e.score desc""").fetchall()
    todo = [r for r in rows if r[0] not in decided]
    print(f"review rows {len(rows)}  decided {len(decided)}  left {len(todo)}")
    chunk = todo[batch * size:(batch + 1) * size]
    for he, hid, ben, exp, score, matn, num in chunk:
        print("=" * 78)
        print(f"[{he}]  {hid} #{num}  score {score}")
        print("MATN:", (matn or "")[:260])
        b = (ben or "").strip()
        print("BENEFIT:", b[:500])
        if exp:
            print("EXPL:", exp[:200])

if __name__ == "__main__":
    main()
