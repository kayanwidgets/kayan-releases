import gzip, json, re, sqlite3, collections, sys

DB='app/src/main/assets/hadith.db'
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s):
    return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))

MARK=re.compile(r'قَ?وْ?لُ?هُ?\s*:?')
def segments(text):
    """split on قوله markers; each segment -> (quote_compact, segment_text)"""
    idx=[m.start() for m in MARK.finditer(text)]
    if not idx: return []
    out=[]
    for k,st in enumerate(idx):
        end=idx[k+1] if k+1<len(idx) else len(text)
        seg=text[st:end]
        m=MARK.match(seg)
        rest=seg[m.end():] if m else seg
        # quote candidates: every parenthesised run, plus the head after the marker
        cands=[q for q in re.findall(r'[\(（]([^\)）]{10,400})[\)）]', rest)]
        head=rest.lstrip(' :،')
        if head and not head.startswith('('):
            cands.append(head[:220])
        qs=[norm(c) for c in cands]
        qs=[q for q in qs if len(q)>=14]
        out.append((qs, seg.strip()))
    return out

def load(coll):
    con=sqlite3.connect(DB); cur=con.cursor()
    cur.execute("SELECT id,number,abd_baqi,text,kitab_title,bab_title FROM hadiths WHERE coll=?", (coll,))
    return cur.fetchall()

def keynum(coll, row):
    if coll=='bukhari':
        return row[1]
    ab=row[2]
    if not ab: return None
    m=re.match(r'\s*(\d+)', str(ab))
    return int(m.group(1)) if m else None

def run(coll, path, win=3, qlen=40):
    rows=load(coll)
    byn=collections.defaultdict(list)
    for r in rows:
        k=keynum(coll,r)
        if k is not None: byn[k].append(r)
    entries=json.load(gzip.open(path,'rt',encoding='utf-8'))['entries']
    eby=collections.defaultdict(list)
    for e in entries: eby[e['num']].append(e)
    seg_cache={}
    mapped={}; covered=0; multi=0
    for r in rows:
        hid,num,ab,text,kit,bab=r
        k=keynum(coll,r)
        if k is None: continue
        tc=norm(text)
        best=None
        for d in range(0,win+1):
            cands=[]
            for nn in ([k] if d==0 else [k-d,k+d]):
                for e in eby.get(nn,[]):
                    for qs,seg in segments(e['sharh']):
                        for q in qs:
                            if q[:qlen] in tc:
                                cands.append((abs(nn-k), len(seg), nn, seg)); break
                        else: continue
                        break
            if cands:
                cands.sort(key=lambda c:(c[0], -c[1]))
                best=cands[0]; break
        if best:
            mapped[hid]={'entry':best[2],'offset':k-best[2],'text':best[3]}
            covered+=1
    print(coll,'rows',len(rows),'with commentary',covered, f'{100*covered/len(rows):.1f}%')
    return mapped, rows

if __name__=='__main__':
    mb, rb = run('bukhari','sharh/sharh_bukhari.json.gz')
    mm, rm = run('muslim','sharh/sharh_muslim.json.gz')
    json.dump({'bukhari':mb,'muslim':mm}, open('sharh/align_map.json','w'), ensure_ascii=False)
    import statistics
    for name,m in (('bukhari',mb),('muslim',mm)):
        L=[len(v['text']) for v in m.values()]
        if L: print(name,'segment len median',int(statistics.median(L)),'min',min(L))
