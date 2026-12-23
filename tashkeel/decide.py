#!/usr/bin/env python3
"""Record benefit decisions: decide.py 5457:ok 65066:no ..."""
import json, os, sys
DEC = "/workspace/hadith/work/benefits_manual.json"
d = json.load(open(DEC, encoding="utf-8")) if os.path.exists(DEC) else {}
for arg in sys.argv[1:]:
    he, verdict = arg.split(":")
    d[he] = {"ok": verdict == "ok", "at": "2026-12-23"}
json.dump(d, open(DEC, "w", encoding="utf-8"), ensure_ascii=False, indent=0)
print("decided", len(d), "accepted", sum(1 for v in d.values() if v["ok"]),
      "rejected", sum(1 for v in d.values() if not v["ok"]))
