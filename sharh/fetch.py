"""Gentle turath.io page fetcher.

The page API throttles hard: parallel bursts got 0 ok / 150 fail. So this walks
pages one at a time with a 5-8 s gap (the range the user asked for), and on a
refusal it backs off 20 s / 60 s / 150 s before giving up on that page. Three
refusals in a row means the door is shut for now: the run stops and says so.

usage: fetch.py <book> <budget-seconds> <start> <end> [--gap 6]
"""
import json, os, random, sys, time, urllib.request

args = [a for a in sys.argv[1:] if not a.startswith('--')]
opts = dict(zip([a for a in sys.argv[1:] if a.startswith('--')],
                [a for a in sys.argv[1:] if not a.startswith('--')][3:]))
book, budget, start, end = args[0], float(args[1]), int(args[2]), int(args[3])
gap = float(opts.get('--gap', 6.0))
out = f'/workspace/hadith/sharh/pages/{book}'
os.makedirs(out, exist_ok=True)
BACKOFF = (20, 60, 150)


def fetch(p):
    for i, wait in enumerate(BACKOFF):
        try:
            u = f'https://api.turath.io/page?book_id={book}&pg={p}'
            req = urllib.request.Request(u, headers={'user-agent': 'hadith-app/1.0'})
            r = urllib.request.urlopen(req, timeout=25)
            raw = r.read().decode('utf-8')
            d = json.loads(raw)
            if not d or not d.get('text'):
                return 'empty'
            with open(f'{out}/{p}.json', 'w') as fh:
                fh.write(json.dumps(d, ensure_ascii=False))
            return 'ok'
        except Exception as e:
            if i == len(BACKOFF) - 1:
                print('  fail', p, type(e).__name__, str(e)[:80], flush=True)
                return 'fail'
            time.sleep(wait)
    return 'fail'


t0 = time.time()
n = {'ok': 0, 'empty': 0, 'fail': 0, 'skip': 0}
streak = 0
for p in range(start, end):
    if time.time() - t0 > budget:
        break
    if os.path.exists(f'{out}/{p}.json'):
        n['skip'] += 1
        continue
    res = fetch(p)
    n[res] += 1
    streak = streak + 1 if res == 'fail' else 0
    if streak >= 3:
        print('door shut: 3 refusals in a row, stopping at page', p, flush=True)
        break
    if res == 'ok':
        time.sleep(gap + random.uniform(0, 2))
print(book, ' '.join(f'{k}={v}' for k, v in n.items()),
      'elapsed', round(time.time() - t0, 1), 'files', len(os.listdir(out)))
