#!/usr/bin/env python3
"""Fetch page text of a turath.io book into work/pages/<book>/<pg>.json

usage: fetch_turath.py <book_id> <start> <end> <budget_seconds> [workers]
Resumable: existing files are skipped. Retries each page up to 3 times.
Stops early if the server starts refusing (429/5xx) so we never hammer it.
"""
import json, os, sys, time, urllib.request, urllib.error
from concurrent.futures import ThreadPoolExecutor

book, start, end, budget = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), float(sys.argv[4])
workers = int(sys.argv[5]) if len(sys.argv) > 5 else 4
out = f'/workspace/hadith/work/pages/{book}'
os.makedirs(out, exist_ok=True)
UA = 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36'
t0 = time.time()
refusals = [0]
lock = __import__('threading').Lock()


def get(pg):
    if time.time() - t0 > budget:
        return 'late'
    path = f'{out}/{pg}.json'
    if os.path.exists(path):
        return 'skip'
    url = f'https://api.turath.io/page?book_id={book}&pg={pg}'
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={'user-agent': UA, 'accept': 'application/json'})
            raw = urllib.request.urlopen(req, timeout=30).read()
            d = json.loads(raw)
            if not d or 'text' not in d or not d.get('text'):
                return 'empty'
            with open(path, 'w') as fh:
                json.dump(d, fh, ensure_ascii=False)
            return 'ok'
        except urllib.error.HTTPError as e:
            if e.code in (429, 500, 502, 503, 504):
                with lock:
                    refusals[0] += 1
                time.sleep(1.5 * (attempt + 1))
                continue
            return f'http{e.code}'
        except Exception:
            time.sleep(1.0 * (attempt + 1))
    return 'fail'


todo = [p for p in range(start, end + 1) if not os.path.exists(f'{out}/{p}.json')]
n = {'ok': 0, 'empty': 0, 'skip': (end - start + 1) - len(todo), 'fail': 0, 'late': 0}
empties = []
with ThreadPoolExecutor(max_workers=workers) as ex:
    for pg, res in zip(todo, ex.map(get, todo)):
        n[res] = n.get(res, 0) + 1
        if res == 'empty':
            empties.append(pg)
        if refusals[0] > 40 and n['ok'] < 5:
            break
print(book, ' '.join(f'{k}={v}' for k, v in n.items()), 'refusals', refusals[0],
      'elapsed', round(time.time() - t0, 1), 'files', len(os.listdir(out)),
      'first_empty', empties[:5])
