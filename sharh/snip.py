import json,re,urllib.request,urllib.parse,sqlite3,sys
UA={'user-agent':'hadith-app/1.0'}
def api(u):
    return json.loads(urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=25).read().decode())
def search(book,q):
    u='https://api.turath.io/search?q='+urllib.parse.quote(q)+'&book_id='+str(book)
    return api(u).get('data',[])
def page(book,pg):
    return api(f'https://api.turath.io/page?book_id={book}&pg={pg}')
AR='٠١٢٣٤٥٦٧٨٩'
def ar(n): return ''.join(AR[int(c)] if c.isdigit() else c for c in str(n))
def windows(t,n=28):
    t=re.sub(r'\s+',' ',t)
    return [t[i:i+n] for i in range(0,max(1,len(t)-n),40)]
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
def db(coll,num):
    if coll=='bukhari':
        cur.execute("SELECT number,text,kitab_title,bab_title FROM hadiths WHERE coll='bukhari' AND number=?",(num,)); return cur.fetchone()
    cur.execute("SELECT number,text,kitab_title,bab_title FROM hadiths WHERE coll='muslim' AND abd_baqi=? LIMIT 1",(str(num),)); return cur.fetchone()
def build(book,coll,num):
    r=db(coll,num)
    txt=r[1]
    # find the page by searching a distinctive window of the hadith
    ws=[w for w in windows(txt) if len(w)>=25]
    pg=None
    for w in ws[1:6]:
        hits=search(book,w)
        if hits: pg=hits[0]['meta'] and json.loads(hits[0]['meta'])['page_id']; break
    if pg is None: return None
    pages={}
    for p in range(pg-2,pg+6):
        d=page(book,p)
        if d: pages[p]=d['text']
    blob='\n'.join(pages[p] for p in sorted(pages))
    return dict(pg=pg, blob=blob, r=r)
out={}
for coll,num in (('bukhari',1),('bukhari',2),('bukhari',5027),('muslim',45),('muslim',55),('muslim',101)):
    book=1673 if coll=='bukhari' else 1711
    d=build(book,coll,num)
    print('==',coll,num,'page',d['pg'] if d else None, 'blob',len(d['blob']) if d else 0)
    if d:
        open(f'sharh/pg_{coll}_{num}.txt','w').write(d['blob'])
        # locate our hadith text inside the blob
        idx=-1
        for w in windows(d['r'][1])[1:6]:
            i=d['blob'].find(w)
            if i>=0: idx=i; break
        print('   match at',idx)
        if idx>=0: print('   ...',d['blob'][max(0,idx-200):idx+300].replace('\n',' ')[:500])
