import gzip, json, re, sqlite3, sys, collections

DB='app/src/main/assets/hadith.db'
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s):
    s=HARAKAT.sub('',s).translate(MAP)
    return KEEP.sub('',s)

QRE=re.compile(r'قَ?وْ?لُ?هُ?|قوله')

def segments(text):
    """split a commentary block on قوله markers -> list of (marker_pos, quote_head, full_text)"""
    idx=[m.start() for m in QRE.finditer(text)]
    if not idx: return []
    out=[]
    for k,st in enumerate(idx):
        end=idx[k+1] if k+1<len(idx) else len(text)
        seg=text[st:end]
        # quote = inside the first parentheses, else the head of the segment
        m=re.search(r'[\(（]([^\)）]{8,400})[\)）]',seg)
        q=m.group(1) if m else seg[len(m.group(0)) if m else 0:][:200]
        out.append((st,q,seg))
    return out

con=sqlite3.connect(DB); cur=con.cursor()
cur.execute("SELECT id,number,kitab_n,text FROM hadiths WHERE coll='bukhari'")
rows=cur.fetchall()
H={}
bynum=collections.defaultdict(list)
for i,n,k,t in rows:
    c=norm(t or '')
    H[i]=(n,k,c); bynum[n].append(i)
print('bukhari accepted rows', len(rows))

sh=json.load(gzip.open('sharh/sharh_bukhari.json.gz','rt',encoding='utf-8'))['entries']
tot_seg=0; hit=0; hitwin=0; offs=collections.Counter(); miss=[]
for e in sh:
    N=e['num']; segs=segments(e['sharh'])
    tot_seg+=len(segs)
    for st,q,seg in segs:
        qc=norm(q)[:40]
        if len(qc)<12: continue
        cands=[]
        for d in range(0,9):
            for nn in ([N] if d==0 else [N-d,N+d]):
                for i in bynum.get(nn,[]):
                    if qc in H[i][2]: cands.append((nn-N,i))
            if cands: break
        if cands:
            hitwin+=1; offs[cands[0][0]]+=1
        else:
            miss.append((N,qc,seg[:80]))
print('entries',len(sh),'segments',tot_seg,'matched within +-8',hitwin,'unmatched',len(miss))
print('offset histogram (matched):',dict(sorted(offs.items())))
json.dump([(n,q) for n,q,_ in miss[:400]], open('sharh/miss_bukhari.json','w'), ensure_ascii=False)
print('sample misses:', [(n,q[:30]) for n,q,_ in miss[:8]])
