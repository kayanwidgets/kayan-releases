#!/usr/bin/env python3
"""Split «البيان والتعريف في أسباب ورود الحديث» (shamela 6000) into entries,
then keep the occasion for each. Nothing is written to the database here."""
import json, glob, os, re

PAGES = "/tmp/hw/pages/6000"

HAR = re.compile(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
HON = re.compile(r'صلى الله عَلَيْهِ وَسلم|صلى الله عليه وسلم|صلى الله عَلَيْهِ وسلّم')
NON = re.compile(r'[^\u0621-\u064a0-9 ]+')

def norm(s):
    s = HAR.sub("", s or "")
    s = HON.sub(" ", s)
    s = re.sub(r'[\u0660-\u0669]', lambda m: str(ord(m.group()) - 0x660), s)
    s = NON.sub(" ", s)
    return re.sub(r'\s+', " ", s).strip()

def main():
    fs = sorted((int(os.path.basename(f)[:-5]), f) for f in glob.glob(PAGES + "/*.json"))
    entries, cur = [], None
    for pg, f in fs:
        text = json.load(open(f))["text"]
        for line in text.split("\n"):
            m = re.match(r'^\(([\u0660-\u0669\d]{1,4})\)\s*(.*)$', line.strip())
            if m:
                if cur:
                    entries.append(cur)
                cur = {"num": m.group(1), "page": pg, "text": m.group(2)}
            elif cur is not None:
                cur["text"] += "\n" + line
    if cur:
        entries.append(cur)
    print("entries", len(entries))
    HARAKA = re.compile(r'[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
    PAT = re.compile(r'(وسببه|سببه|وسبب ذلك|سبب ذلك|وسبب ورود|سبب ورود)')
    keep = []
    for e in entries:
        t = e["text"]
        idx, plain = [], []
        for i, ch in enumerate(t):
            if HARAKA.match(ch):
                continue
            plain.append(ch)
            idx.append(i)
        m = PAT.search("".join(plain))
        if not m:
            continue
        cut = idx[m.start()]
        e["hadith"] = t[:cut].strip()
        e["occasion"] = t[cut:].strip()
        keep.append(e)
    print("entries with an occasion", len(keep))
    json.dump(keep, open("/workspace/hadith/work/asbab_entries.json", "w", encoding="utf-8"),
              ensure_ascii=False)
    for e in keep[:3]:
        print("=" * 60)
        print(e["num"], "p", e["page"])
        print("H:", norm(e["hadith"])[:170])
        print("O:", e["occasion"][:220])

if __name__ == "__main__":
    main()
