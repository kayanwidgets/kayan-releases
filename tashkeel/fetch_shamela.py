#!/usr/bin/env python3
"""Fetch book pages from shamela.ws into the same JSON cache format the turath
fetcher uses: {"meta": <json string>, "text": <plain text>} at
/tmp/hw/pages/<book>/<pg>.json  (override root with PAGEROOT).

usage: fetch_shamela.py BOOK START END WORKERS [SECONDS]
"""
import json, os, re, html, sys, time, threading, queue
import urllib.request, urllib.error

UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
ROOT = os.environ.get("PAGEROOT", "/tmp/hw/pages")

def get(url, tries=4):
    last = None
    for i in range(tries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept-Language": "ar"})
            with urllib.request.urlopen(req, timeout=20) as r:
                return r.read().decode("utf-8", "replace")
        except urllib.error.HTTPError as e:
            last = e
            if e.code in (429, 503):
                time.sleep(2 + 2 * i)
                continue
            if e.code == 404:
                return None
            time.sleep(1 + i)
        except Exception as e:
            last = e
            time.sleep(1 + i)
    raise last if last else RuntimeError("fail")

def clean(s):
    s = re.sub(r"<script.*?</script>", " ", s, flags=re.S)
    s = re.sub(r"<span[^>]*class=\"c\d+\"[^>]*>|</span>", "", s)
    s = re.sub(r"<br\s*/?>", "\n", s)
    s = re.sub(r"</p>", "\n", s)
    s = re.sub(r"<[^>]+>", " ", s)
    s = html.unescape(s)
    s = re.sub(r"[ \t\r\f\v]+", " ", s)
    s = re.sub(r" *\n *", "\n", s)
    return s.strip()

def parse(page, s):
    m = re.search(r'<div class="nass"[^>]*>(.*?)</article>', s, re.S)
    if not m:
        return None
    text = clean(m.group(1))
    if not text:
        return None
    t = re.search(r"ج(\d+) - ص(\d+)", s)
    vol = t.group(1) if t else ""
    printed = t.group(2) if t else ""
    title = re.search(r"<title>(.*?)</title>", s, re.S)
    book_name = ""
    headings = []
    if title:
        parts = [p.strip() for p in html.unescape(title.group(1)).split(" - ")]
        # ج3 - ص74 - كتاب عمدة القاري ... - باب ... - المكتبة الشاملة
        if len(parts) >= 4:
            book_name = parts[2]
            headings = [p for p in parts[3:-1] if p]
    meta = {"page_id": page, "page": printed, "vol": vol, "book_name": book_name,
            "headings": headings, "source": "shamela.ws"}
    return {"meta": json.dumps(meta, ensure_ascii=False), "text": text}

def main():
    book, start, end = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
    workers = int(sys.argv[4]) if len(sys.argv) > 4 else 4
    budget = float(sys.argv[5]) if len(sys.argv) > 5 else 95.0
    d = os.path.join(ROOT, book)
    os.makedirs(d, exist_ok=True)
    todo = [p for p in range(start, end + 1) if not os.path.exists(os.path.join(d, f"{p}.json"))]
    q = queue.Queue()
    for p in todo:
        q.put(p)
    stats = {"ok": 0, "fail": 0, "empty": 0}
    lock = threading.Lock()
    stop = time.time() + budget

    def work():
        while True:
            try:
                p = q.get_nowait()
            except queue.Empty:
                return
            if time.time() > stop:
                return
            try:
                s = get(f"https://shamela.ws/book/{book}/{p}")
                if s is None:
                    with lock:
                        stats["empty"] += 1
                    continue
                rec = parse(p, s)
                if rec is None:
                    with lock:
                        stats["empty"] += 1
                    continue
                tmp = os.path.join(d, f".{p}.tmp")
                with open(tmp, "w", encoding="utf-8") as f:
                    json.dump(rec, f, ensure_ascii=False)
                os.replace(tmp, os.path.join(d, f"{p}.json"))
                with lock:
                    stats["ok"] += 1
            except Exception:
                with lock:
                    stats["fail"] += 1

    ths = [threading.Thread(target=work, daemon=True) for _ in range(workers)]
    t0 = time.time()
    for t in ths:
        t.start()
    for t in ths:
        t.join()
    have = len([f for f in os.listdir(d) if f.endswith(".json")])
    print(f"{book} ok={stats['ok']} empty={stats['empty']} fail={stats['fail']} "
          f"elapsed {time.time()-t0:.1f} files {have}")

if __name__ == "__main__":
    main()
