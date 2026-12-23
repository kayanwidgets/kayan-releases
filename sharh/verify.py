import gzip,json,re,sqlite3,collections
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
def load(coll):
    cur.execute("SELECT id,number,abd_baqi,text FROM hadiths WHERE coll=?",(coll,))
    return cur.fetchall()
def first_quote(sharh):
    m=re.search(r'[\(（]([^\)）]{12,400})[\)）]', sharh)
    if m: return norm(m.group(1))
    # prose prefix then قوله without parens
    m=re.search(r'قَ?وْ?لُ?هُ?\s*:?\s*(.{12,200})', sharh)
    return norm(m.group(1)) if m else ''

# --- bukhari: entry num == hadith number ?
rows=load('bukhari'); tc={r[0]:norm(r[3]) for r in rows}; bynum=collections.defaultdict(list)
for r in rows: bynum[r[1]].append(r[0])
b=json.load(gzip.open('sharh/sharh_bukhari.json.gz','rt',encoding='utf-8'))['entries']
tot=same=other=0; bad=[]
for e in b:
    q=first_quote(e['sharh'])[:22]
    if len(q)<14: continue
    tot+=1
    own=any(q in tc[i] for i in bynum.get(e['num'],[]))
    if own: same+=1
    else:
        hit=[n for n,ids in bynum.items() if abs(n-e['num'])<=3 and any(q in tc[i] for i in ids)]
        if hit: other+=1; bad.append((e['num'],hit[:2]))
print(f'bukhari entries with a quote: {tot}; quote found in hadith of same number: {same} ({100*same/tot:.0f}%); found in a neighbour only: {other}; not found nearby: {tot-same-other}')
print('neighbour examples:', bad[:8])

# --- muslim numbering probe
m=json.load(gzip.open('sharh/sharh_muslim.json.gz','rt',encoding='utf-8'))['entries']
rows=load('muslim'); tc={r[0]:norm(r[3]) for r in rows}
ab=collections.defaultdict(list); nm=collections.defaultdict(list)
for r in rows:
    if r[2]:
        mm=re.match(r'\s*(\d+)',str(r[2]))
        if mm: ab[int(mm.group(1))].append(r[0])
    nm[r[1]].append(r[0])
print('muslim distinct abd_baqi', len(ab), 'max', max(ab), '| distinct number', len(nm), 'max', max(nm))
tot=same=other=0
for e in m:
    q=first_quote(e['sharh'])[:22]
    if len(q)<14: continue
    tot+=1
    if any(q in tc[i] for i in ab.get(e['num'],[])): same+=1
    else:
        hit=[n for n in ab if abs(n-e['num'])<=3 and any(q in tc[i] for i in ab[n])]
        if hit: other+=1
print(f'muslim entries with a quote: {tot}; matched by abd_baqi same number: {same} ({100*same/tot:.0f}%); neighbour only: {other}')
