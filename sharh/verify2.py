import gzip,json,re,sqlite3,collections
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
def rows(coll):
    cur.execute("SELECT id,number,abd_baqi,text FROM hadiths WHERE coll=?",(coll,))
    return cur.fetchall()
MARK=re.compile(r'قَ?وْ?لُ?هُ?\s*:?')
def quotes(text):
    out=[]
    for k,st in enumerate([m.start() for m in MARK.finditer(text)]):
        end=[m.start() for m in MARK.finditer(text)][k+1] if False else None
        seg=text[st:st+400]
        for q in re.findall(r'[\(（]([^\)）]{14,400})[\)）]', seg):
            n=norm(q)
            if len(n)>=14: out.append(n)
    return out
def cov(coll,path,keyfn):
    rs=rows(coll); by=collections.defaultdict(list)
    for r in rs:
        k=keyfn(r)
        if k: by[k].append(r[0])
    tc={r[0]:norm(r[3]) for r in rs}
    ent=json.load(gzip.open(path,'rt',encoding='utf-8'))['entries']
    have=set(e['num'] for e in ent)
    hit=0; miss=[]
    for r in rs:
        k=keyfn(r)
        if k and k in have: hit+=1
        else: miss.append(k)
    print(f'{coll}: rows {len(rs)}, rows whose number has an entry: {hit} ({100*hit/len(rs):.1f}%), no entry: {len(miss)}')
    # quote verification: entry num -> does a quote of that entry sit inside a hadith with that number
    ok=0; oknear=0; none=0; tested=0
    for e in ent:
        qs=quotes(e['sharh'])
        if not qs: continue
        tested+=1
        ids=by.get(e['num'],[])
        if any(any(q[:40] in tc[i] for i in ids) for q in qs[:6]): ok+=1
        else:
            near=[n for n in by if abs(n-e['num'])<=2 and any(any(q[:40] in tc[i] for i in by[n]) for q in qs[:6])]
            if near: oknear+=1
            else: none+=1
    print(f'   quote test: {tested} entries with a quote; quote sits in the same-numbered hadith: {ok} ({100*ok/tested:.0f}%); only in a neighbour: {oknear}; nowhere: {none}')
    return by, tc, ent
byb,tcb,entb=cov('bukhari','sharh/sharh_bukhari.json.gz',lambda r:r[1])
bym,tcm,entm=cov('muslim','sharh/sharh_muslim.json.gz',lambda r:(int(re.match(r'\s*(\d+)',str(r[2])).group(1)) if r[2] and re.match(r'\s*(\d+)',str(r[2])) else None))
