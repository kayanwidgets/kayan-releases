"""Locate a Bukhari hadith number in shamela book 1681 (ط السلطانية) by binary
search over printed page ids, then print the page text around that number.

usage: python3 find_hadith.py <target> [lo] [hi]
Page ids run 1..N and the hadith numbers on them rise with the page id, so a
bisect lands on the page holding the number in ~12 requests.
"""
import html
import json
import os
import re
import sys
import time
import urllib.request

BOOK = 1681
UA = ('Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 '
      '(KHTML, like Gecko) Chrome/124.0 Safari/537.36')
CACHE = '/workspace/hadith/sharh/pages/1681'
os.makedirs(CACHE, exist_ok=True)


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


def clean(t):
    t = re.sub(r'<span[^>]*class="anchor"[^>]*>\s*</span>', '', t)
    t = re.sub(r'</p\s*>', '\n', t)
    t = re.sub(r'<br\s*/?>', '\n', t)
    t = re.sub(r'<[^>]+>', '', t)
    t = html.unescape(t)
    t = re.sub(r'[ \t]+', ' ', t)
    t = re.sub(r'\n{3,}', '\n\n', t)
    return t.strip()


def fetch(pid):
    path = f'{CACHE}/{pid}.json'
    if os.path.exists(path):
        try:
            return json.load(open(path))['text']
        except Exception:
            pass
    url = f'https://shamela.ws/book/{BOOK}/{pid}'
    req = urllib.request.Request(url, headers={'user-agent': UA,
                                               'accept-language': 'ar,en;q=0.8'})
    raw = urllib.request.urlopen(req, timeout=25).read().decode('utf-8', 'ignore')
    head, body = nass_div(raw)
    if not body:
        return ''
    text = clean(body)
    json.dump({'meta': json.dumps({'page_id': pid}, ensure_ascii=False), 'text': text},
              open(path, 'w'), ensure_ascii=False)
    time.sleep(0.6)
    return text


AR = str.maketrans('٠١٢٣٤٥٦٧٨٩', '0123456789')


def numbers_on(text):
    """hadith numbers printed at the start of a line: «٧٨٢ - حدثنا …»"""
    out = []
    for line in text.split('\n'):
        m = re.match(r'\s*([٠-٩]{1,4})\s*[-–]\s*', line)
        if m:
            out.append(int(m.group(1).translate(AR)))
    return out


def probe(pid):
    t = fetch(pid)
    return t, numbers_on(t)


def main():
    target = int(sys.argv[1])
    lo = int(sys.argv[2]) if len(sys.argv) > 2 else 100
    hi = int(sys.argv[3]) if len(sys.argv) > 3 else 4000
    print(f'target {target} range {lo}..{hi}', flush=True)
    seen = {}
    for _ in range(16):
        mid = (lo + hi) // 2
        text, nums = probe(mid)
        if not text:
            hi = mid - 1
            continue
        if not nums:
            # page has only a chapter heading; step forward to the next numbered page
            text2, nums = probe(mid + 1)
            if not nums:
                hi = mid - 1
                continue
            mid, text = mid + 1, text2
        lo_n, hi_n = min(nums), max(nums)
        seen[mid] = (lo_n, hi_n)
        print(f'  page {mid}: {lo_n}..{hi_n}', flush=True)
        if lo_n <= target <= hi_n:
            print(f'FOUND page {mid}', flush=True)
            print(text)
            return
        if hi_n < target:
            lo = mid + 1
        else:
            hi = mid - 1
    print('not found', seen)


if __name__ == '__main__':
    main()
