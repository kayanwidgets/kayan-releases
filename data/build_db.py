#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
build_arabic_hadith_db.py — build the صحيح البخاري + صحيح مسلم SQLite database from scratch.

Sources
  texts + structure : open-hadith-data v0.1.0 (samt-qa)  https://github.com/samt-qa/open-hadith-data
                      hadith texts are public domain; the structured records are CC BY 4.0
                      attribution required: "open-hadith-data by samt-qa — CC BY 4.0"
  7 missing Bukhari : fawazahmed0/hadith-api (The Unlicense) https://github.com/fawazahmed0/hadith-api

Usage
  python3 build_arabic_hadith_db.py --workdir ./hadith-data
  python3 build_arabic_hadith_db.py --workdir ./hadith-data --patch-file bukhari-missing-7.json

Output
  <workdir>/hadith-bukhari-muslim.sqlite      (about 41 MB, FTS5 index included)
  <workdir>/bukhari.jsonl.gz, muslim.jsonl.gz (the two source files, kept for rebuilds)

Standard library only. Needs network on the first run (about 235 MB downloaded).
"""

import argparse, gzip, hashlib, json, os, re, sqlite3, sys, time, urllib.request, zipfile

RELEASE_URL = "https://github.com/samt-qa/open-hadith-data/releases/download/v0.1.0/open-hadith-data-0.1.0.zip"
RELEASE_SHA256 = "7d3a5f32f9a509affbb6921b8bbeaf589261e844a1e9db2a2779ea7797f20d7d"
RELEASE_BYTES = 224668402
MEMBERS = {
    "bukhari": "open-hadith-data-0.1.0/jsonl/bukhari.jsonl.gz",
    "muslim": "open-hadith-data-0.1.0/jsonl/muslim.jsonl.gz",
}
EXPECTED_RECORDS = {"bukhari": 7481, "muslim": 7733}
MISSING_BUKHARI = [3028, 4034, 4513, 4514, 6591, 7123, 7125]
FAWAZ_BUKHARI_URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.json"

HARAKAT = re.compile("[\u064B-\u0652\u0670\u0640]")
AR_ONLY = re.compile(r"[^\u0621-\u064A\s]")
TRANSLATE = str.maketrans({"أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا", "ى": "ي", "ة": "ه"})


def norm(s):
    """Search normalisation: must be applied to queries as well. See README-BUILD.md."""
    s = HARAKAT.sub("", s or "")
    s = s.translate(TRANSLATE)
    s = AR_ONLY.sub(" ", s)
    return re.sub(r"\s+", " ", s).strip()


def strip_vowels(s):
    return HARAKAT.sub("", s or "")


def download(url, dest, expect_sha=None, expect_bytes=None, label=""):
    if os.path.exists(dest) and expect_bytes and os.path.getsize(dest) == expect_bytes:
        if not expect_sha or sha256(dest) == expect_sha:
            print("  %s already present, checksum ok" % os.path.basename(dest))
            return dest
    print("  downloading %s%s" % (label or os.path.basename(dest), "" if not expect_bytes else " (%.0f MB)" % (expect_bytes / 1e6)))
    req = urllib.request.Request(url, headers={"User-Agent": "hadith-db-builder/1.0"})
    tmp = dest + ".part"
    done = 0
    t0 = time.time()
    with urllib.request.urlopen(req) as r, open(tmp, "wb") as f:
        while True:
            chunk = r.read(1 << 20)
            if not chunk:
                break
            f.write(chunk)
            done += len(chunk)
            if expect_bytes and done % (20 << 20) < (1 << 20):
                print("    %.0f / %.0f MB" % (done / 1e6, expect_bytes / 1e6))
    os.replace(tmp, dest)
    print("    got %.1f MB in %.1fs" % (os.path.getsize(dest) / 1e6, time.time() - t0))
    if expect_bytes and os.path.getsize(dest) != expect_bytes:
        sys.exit("ERROR: %s is %d bytes, expected %d" % (dest, os.path.getsize(dest), expect_bytes))
    if expect_sha:
        got = sha256(dest)
        if got != expect_sha:
            sys.exit("ERROR: sha256 mismatch for %s\n  got      %s\n  expected %s" % (dest, got, expect_sha))
        print("    sha256 ok")
    return dest


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def load_jsonl(path):
    with gzip.open(path, "rt", encoding="utf-8") as f:
        return [json.loads(line) for line in f if line.strip()]


def load_patch(path, workdir):
    if path:
        data = json.load(open(path, encoding="utf-8"))
        print("  patch loaded from %s (%d texts)" % (path, len(data["hadiths"])))
        return data["hadiths"]
    dest = os.path.join(workdir, "ara-bukhari-fawaz.json")
    download(FAWAZ_BUKHARI_URL, dest, label="fawazahmed0 ara-bukhari.json")
    fa = json.load(open(dest, encoding="utf-8"))["hadiths"]
    by = {}
    for h in fa:
        by.setdefault(int(h["hadithnumber"]), []).append(h)
    out = []
    for n in MISSING_BUKHARI:
        for h in by.get(n, []):
            out.append({"bukhari_number": n, "text": h["text"], "reference": h.get("reference")})
    print("  patch built from fawazahmed0: %d texts for %d numbers" % (len(out), len(MISSING_BUKHARI)))
    return out


def build(records, patch, out_path, keep_patch_vowels=False):
    if os.path.exists(out_path):
        os.remove(out_path)
    db = sqlite3.connect(out_path)
    try:
        db.execute("PRAGMA journal_mode=off")
        db.execute("""CREATE TABLE hadiths(
            id TEXT PRIMARY KEY, coll TEXT NOT NULL, number INT, abd_baqi TEXT, numbers_json TEXT,
            kitab_n INT, kitab_title TEXT, bab_n INT, bab_title TEXT,
            text TEXT NOT NULL, text_plain TEXT NOT NULL, matn_plain TEXT,
            narrators TEXT)""")
        db.execute("""CREATE VIRTUAL TABLE fts USING fts5(
            text_plain, matn_plain, content='hadiths', content_rowid='rowid',
            tokenize="unicode61 remove_diacritics 2")""")
        db.execute("CREATE TABLE patches(id TEXT PRIMARY KEY, source TEXT, note TEXT)")

        rows = []
        for coll, recs in records.items():
            for r in recs:
                rows.append((
                    r["id"], coll, r.get("number"),
                    (r.get("numbers") or {}).get("abd_al_baqi"),
                    json.dumps(r.get("numbers") or {}, ensure_ascii=False),
                    (r.get("kitab") or {}).get("n"), (r.get("kitab") or {}).get("title"),
                    (r.get("bab") or {}).get("n") or 0, (r.get("bab") or {}).get("title"),
                    r["text"], r.get("text_plain") or norm(r["text"]),
                    norm(r.get("matn") or ""),
                    json.dumps(r.get("narrators") or [], ensure_ascii=False),
                ))
        db.executemany("INSERT INTO hadiths VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", rows)

        # patch: the seven Bukhari numbers with no record in the base edition
        if patch:
            order = sorted(rows, key=lambda x: (x[1], x[2] or 0))
            for p in patch:
                n = int(p["bukhari_number"])
                if any(r[0] == "bukhari:%d" % n for r in rows):
                    continue
                prev = [r for r in order if r[1] == "bukhari" and (r[2] or 0) < n]
                kitab = prev[-1] if prev else None
                text = p["text"] if keep_patch_vowels else strip_vowels(p["text"])
                hid = "bukhari:%d" % n
                db.execute("INSERT INTO hadiths VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", (
                    hid, "bukhari", n, str(n), json.dumps({"printed": [n]}),
                    kitab[5] if kitab else None, kitab[6] if kitab else None,
                    0, None, text, norm(text), "",
                    json.dumps([], ensure_ascii=False)))
                db.execute("INSERT INTO patches VALUES (?,?,?)", (
                    hid, "fawazahmed0/hadith-api (Unlicense)",
                    "number absent from the base edition; kitab inferred from the nearest preceding record; bab unknown; verify against the printed page"))

        db.execute("INSERT INTO fts(fts) VALUES('rebuild')")
        db.execute("CREATE INDEX i_coll_kitab ON hadiths(coll, kitab_n, bab_n, number)")
        db.execute("INSERT INTO fts(fts) VALUES('optimize')")
        db.commit()
        db.execute("VACUUM")
        db.close()
    except sqlite3.OperationalError as e:
        db.close()
        if "fts5" in str(e).lower():
            sys.exit("ERROR: this Python's sqlite3 has no FTS5 support. Use a build with FTS5 "
                     "(standard on CPython 3.11+ / most distro builds).")
        raise


def verify(out_path, records, patch):
    print("\n=== verification ===")
    db = sqlite3.connect(out_path)
    ok = True
    for coll in ("bukhari", "muslim"):
        n = db.execute("SELECT count(*) FROM hadiths WHERE coll=?", (coll,)).fetchone()[0]
        k = db.execute("SELECT count(DISTINCT kitab_n) FROM hadiths WHERE coll=?", (coll,)).fetchone()[0]
        b = db.execute("SELECT count(*) FROM (SELECT DISTINCT kitab_n,bab_n FROM hadiths WHERE coll=? AND bab_n>0)", (coll,)).fetchone()[0]
        patched = db.execute("SELECT count(*) FROM patches WHERE id LIKE ?", (coll + ":%",)).fetchone()[0]
        base = n - patched
        exp = EXPECTED_RECORDS[coll]
        flag = "ok" if base == exp else "MISMATCH"
        if base != exp:
            ok = False
        print("  %-8s base records %5d (expected %5d, %s) | patched %d | كتب %3d | أبواب %4d"
              % (coll, base, exp, flag, patched, k, b))

    nums = set()
    for r in records["bukhari"]:
        for n in (r.get("numbers") or {}).get("printed") or []:
            nums.add(int(n))
    for p in patch or []:
        nums.add(int(p["bukhari_number"]))
    missing = [n for n in range(1, 7564) if n not in nums]
    print("  Bukhari numbers 1..7563 present: %d ; missing: %s"
          % (len(nums), missing if missing else "none"))
    if missing:
        ok = False
    ab = db.execute("SELECT count(*), max(CAST(abd_baqi AS INT)) FROM hadiths "
                    "WHERE coll='muslim' AND abd_baqi GLOB '[0-9]*'").fetchone()
    print("  Muslim records carrying an Abd al-Baqi number: %d (highest %s, expected 3033)" % (ab[0], ab[1]))
    if ab[1] != 3033:
        ok = False

    for q, expect_hits in (("الدين النصيحه", 1), ("ابو هريره", None)):
        t = time.time()
        rows = db.execute("""SELECT h.id, h.kitab_title, h.bab_title,
                                    snippet(fts,0,'[',']','…',10)
                             FROM fts JOIN hadiths h ON h.rowid=fts.rowid
                             WHERE fts MATCH ? LIMIT 3""", ('"%s"' % q,)).fetchall()
        ms = (time.time() - t) * 1000
        print("  query %-18r %5.1f ms -> %d hits" % (q, ms, len(rows)))
        for r in rows[:1]:
            print("      %s | %s | %s | %s" % (r[0], r[1], r[2], (r[3] or "")[:70]))
    db.close()
    size = os.path.getsize(out_path) / 1e6
    print("  database: %s (%.1f MB) sha256 %s" % (out_path, size, sha256(out_path)[:16] + "…"))
    print("  RESULT:", "PASS" if ok else "FAIL — inspect the numbers above")
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--workdir", default="./hadith-data")
    ap.add_argument("--patch-file", default=None, help="bukhari-missing-7.json; if omitted it is rebuilt from fawazahmed0")
    ap.add_argument("--keep-patch-vowels", action="store_true", help="keep harakat in the 7 patched hadiths (default: stripped for consistency)")
    args = ap.parse_args()

    os.makedirs(args.workdir, exist_ok=True)
    print("[1/4] source release")
    zip_path = download(RELEASE_URL, os.path.join(args.workdir, "open-hadith-data-0.1.0.zip"),
                        RELEASE_SHA256, RELEASE_BYTES, "open-hadith-data-0.1.0.zip")

    print("[2/4] extracting the two collections")
    with zipfile.ZipFile(zip_path) as z:
        for coll, member in MEMBERS.items():
            dest = os.path.join(args.workdir, os.path.basename(member))
            if not os.path.exists(dest):
                with z.open(member) as src, open(dest, "wb") as out:
                    out.write(src.read())
            print("  %s -> %s" % (member, dest))

    print("[3/4] loading records and the 7-number patch")
    records = {coll: load_jsonl(os.path.join(args.workdir, os.path.basename(m))) for coll, m in MEMBERS.items()}
    for coll, recs in records.items():
        print("  %-8s %d records" % (coll, len(recs)))
    patch = load_patch(args.patch_file, args.workdir)

    print("[4/4] building the database")
    out = os.path.join(args.workdir, "hadith-bukhari-muslim.sqlite")
    t0 = time.time()
    build(records, patch, out, args.keep_patch_vowels)
    print("  built in %.1fs" % (time.time() - t0))
    sys.exit(0 if verify(out, records, patch) else 1)


if __name__ == "__main__":
    main()
