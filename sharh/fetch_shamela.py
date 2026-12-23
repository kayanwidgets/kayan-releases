"""Fetch فتح الباري / شرح النووي pages from shamela.ws as text.

turath.io/page is rate limited (429 even at 6-8 s spacing). shamela.ws serves the
same books under the same page ids, as HTML text, and the ids match the ones
already on disk, so a missing page can be filled in directly.

Saves the same {"meta": ..., "text": ...} shape the turath fetcher produced.

usage: fetch_shamela.py <book> <budget-seconds> <start> <end> [--gap 2.5]
"""
import html
import json
import os
import random
import re
import sys
import time
import urllib.request

args = [a for a in sys.argv[1:] if not a.startswith('--')]
book, budget, start, end = args[0], float(args[1]), int(args[2]), int(args[3])
gap, workers = 2.5, 1
for a in sys.argv[1:]:
    if a.startswith('--gap'):
        gap = float(a.split('=', 1)[1]) if '=' in a else gap
    if a.startswith('--workers'):
        workers = int(a.split('=', 1)[1]) if '=' in a else workers
out = f'/workspace/hadith/sharh/pages/{book}'
os.makedirs(out, exist_ok=True)

UA = ('Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 '
      '(KHTML, like Gecko) Chrome/124.0 Safari/537.36')


def nass_div(s):
    i = s.find('<div class="nass"')
    if i < 0:
        return None, ''
    head_end = s.find('>', i)
    head = s[i:head_end]
    depth = 1
    j = head_end + 1
    while depth and j < len(s):
        nxt_open = s.find('<div', j)
        nxt_close = s.find('</div>', j)
        if nxt_close < 0:
            break
        if 0 <= nxt_open < nxt_close:
            depth += 1
            j = nxt_open + 4
        else:
            depth -= 1
            j = nxt_close + 6
    return head, s[head_end + 1:j - 6]


def clean(fragment):
    t = fragment
    t = re.sub(r'<span[^>]*class="anchor"[^>]*>\s*</span>', '', t)
    t = re.sub(r'</p\s*>', '\n', t)
    t = re.sub(r'<br\s*/?>', '\n', t)
    t = re.sub(r'<[^>]+>', '', t)
    t = html.unescape(t)
    t = re.sub(r'[ \t]+', ' ', t)
    t = re.sub(r'\n{3,}', '\n\n', t)
    return t.strip()


def fetch(pid):
    url = f'https://shamela.ws/book/{book}/{pid}'
    req = urllib.request.Request(url, headers={'user-agent': UA,
                                               'accept-language': 'ar,en;q=0.8'})
    raw = urllib.request.urlopen(req, timeout=25).read().decode('utf-8', 'ignore')
    head, body = nass_div(raw)
    if not body:
        return 'empty'
    num = re.search(r'data-page-num="(\d+)"', head or '')
    m = re.search(r'<title>(.*?)</title>', raw, re.S)
    title = html.unescape(m.group(1)) if m else ''
    vol = re.match(r'\s*(ج[^\s-]+)', title)
    rec = {
        'meta': json.dumps({
            'page_id': pid,
            'page': int(num.group(1)) if num else None,
            'vol': vol.group(1) if vol else '',
            'book_name': (title.split(' - ')[2].strip()
                          if len(title.split(' - ')) > 2 else ''),
            'source': 'shamela.ws',
            'url': url,
        }, ensure_ascii=False),
        'text': clean(body),
    }
    with open(f'{out}/{pid}.json', 'w') as fh:
        json.dump(rec, fh, ensure_ascii=False)
    return 'ok'


t0 = time.time()
n = {'ok': 0, 'empty': 0, 'fail': 0, 'skip': 0}
todo = [p for p in range(start, end) if not os.path.exists(f'{out}/{p}.json')]
n['skip'] = (end - start) - len(todo)
from concurrent.futures import ThreadPoolExecutor


def worker(pid):
    if time.time() - t0 > budget:
        return 'late'
    try:
        res = fetch(pid)
    except Exception as e:
        print('  fail', pid, type(e).__name__, str(e)[:90], flush=True)
        res = 'fail'
    time.sleep(gap + random.uniform(0, 1.0))
    return res


with ThreadPoolExecutor(max_workers=workers) as ex:
    for res in ex.map(worker, todo):
        if res in n:
            n[res] += 1
print(book, ' '.join(f'{k}={v}' for k, v in n.items()),
      'elapsed', round(time.time() - t0, 1), 'files', len(os.listdir(out)))
