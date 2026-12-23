import json,re,urllib.request,urllib.parse,sqlite3
UA={'user-agent':'hadith-app/1.0'}
def api(u): return json.loads(urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=25).read().decode())
def search(book,q): return api('https://api.turath.io/search?q='+urllib.parse.quote(q)+'&book_id='+str(book)).get('data',[])
def page(book,pg): return api(f'https://api.turath.io/page?book_id={book}&pg={pg}')
AR='٠١٢٣٤٥٦٧٨٩'
def ar(n): return ''.join(AR[int(c)] if c.isdigit() else c for c in str(n))
HAR=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('',HAR.sub('',s or '').translate(MP))
def wins(t,n=24):
    t=norm(t); return [t[i:i+n] for i in range(0,max(1,len(t)-n),30)]
def swords(t,k=6):
    t=HAR.sub('',t or '').translate(MP)
    w=[x for x in re.split(r'[\s،:؛.\u061F!؟«»\"\'()\[\]]+',t) if len(x)>2]
    return [' '.join(w[i:i+k]) for i in range(0,max(1,len(w)-k),2)]
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
def db(coll,num):
    if coll=='bukhari':
        cur.execute("SELECT number,text,kitab_title,bab_title FROM hadiths WHERE coll='bukhari' AND number=?",(num,))
    else:
        cur.execute("SELECT number,text,kitab_title,bab_title FROM hadiths WHERE coll='muslim' AND abd_baqi=? LIMIT 1",(str(num),))
    return cur.fetchone()
def earliest_page(book,txt):
    best=None
    for w in swords(txt)[1:6]:
        for h in search(book,w)[:6]:
            m=json.loads(h['meta']); p=m['page_id']
            if best is None or p<best: best=p
        if best: break
    return best
def marker(n):
    return re.compile(r'(?:^|[\s\.\n])\[?[\(\[]?'+ar(n)+r'[\)\]]?\]?\s*[-–—]')
def grab(book,coll,num,span=6):
    r=db(coll,num); txt=r[1]
    pg=earliest_page(book,txt)
    if not pg: return None
    blob='\n'.join((page(book,p) or {}).get('text','') for p in range(max(1,pg-1),pg+span))
    nb=norm(blob); wn=norm(txt)
    idx=nb.find(wn[:40]) if len(wn)>=40 else -1
    m=marker(num).search(blob)
    start=m.start() if m else None
    m2=marker(num+1).search(blob, m.end()) if m else None
    body=blob[start:m2.start()] if start is not None and m2 else (blob[start:start+6000] if start is not None else blob[:6000])
    return dict(pg=pg, body=body.strip(), found=idx>=0, r=r, blob=blob)
for coll,num in (('bukhari',1),('bukhari',2),('bukhari',5027),('muslim',45),('muslim',55),('muslim',101)):
    book=1673 if coll=='bukhari' else 1711
    d=grab(book,coll,num)
    print('='*10,coll,num,'startpage',d['pg'],'hadith-text-found-in-pages',d['found'],'len',len(d['body']))
    print(d['body'][:420].replace('\n',' '))
    open(f'sharh/raw_{coll}_{num}.txt','w').write(d['body'])
