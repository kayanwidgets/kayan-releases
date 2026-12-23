import gzip, json, re, sqlite3, collections, statistics

DB='app/src/main/assets/hadith.db'
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))

MARK=re.compile(r'قَ?وْ?لُ?هُ?\s*:?')
def segments(text):
    idx=[m.start() for m in MARK.finditer(text)]
    if not idx: return []
    out=[]
    for k,st in enumerate(idx):
        end=idx[k+1] if k+1<len(idx) else len(text)
        out.append((norm(text[st:end]), text[st:end].strip()))
    return out

def windows(c, n=3, w=28):
    """sample windows across the hadith text"""
    if len(c)<w: return [c] if len(c)>=12 else []
    if len(c)<=w*3: return [c[:w], c[len(c)//2:len(c)//2+w], c[-w:]][:n]
    pos=[0, len(c)//4, len(c)//2, (3*len(c))//4, len(c)-w]
    return [c[p:p+w] for p in pos][:5]

def keynum(coll,row):
    if coll=='bukhari': return row[1]
    ab=row[2]
    if not ab: return None
    m=re.match(r'\s*(\d+)', str(ab)); return int(m.group(1)) if m else None

def run(coll,path,win=2):
    cur=sqlite3.connect(DB).cursor()
    cur.execute("SELECT id,number,abd_baqi,text FROM hadiths WHERE coll=?", (coll,))
    rows=cur.fetchall()
    entries=json.load(gzip.open(path,'rt',encoding='utf-8'))['entries']
    eby=collections.defaultdict(list)
    for e in entries: eby[e['num']].append(e)
    segc={}
    def segs(nn):
        if nn not in segc:
            out=[]
            for e in eby.get(nn,[]): out+=segments(e['sharh'])
            segc[nn]=out
        return segc[nn]
    mapped={}
    for hid,num,ab,text in rows:
        k=keynum(coll,(hid,num,ab,text))
        if k is None: continue
        ws=windows(norm(text))
        if not ws: continue
        found=None
        for d in range(0,win+1):
            for nn in ([k] if d==0 else [k-d,k+d]):
                for segc_, seg in segs(nn):
                    score=sum(1 for w in ws if w in segc_)
                    if score>=1 and (found is None or score>found[0]):
                        found=(score, nn, seg)
                if found and found[0]>=2: break
            if found and found[0]>=2: break
        if found: mapped[hid]={'entry':found[1],'score':found[0],'text':found[2]}
    print(coll,'rows',len(rows),'mapped',len(mapped),f'{100*len(mapped)/len(rows):.1f}%',
          'score>=2:',sum(1 for v in mapped.values() if v['score']>=2),
          'median len',int(statistics.median([len(v['text']) for v in mapped.values()] or [0])))
    return mapped

mb=run('bukhari','sharh/sharh_bukhari.json.gz')
mm=run('muslim','sharh/sharh_muslim.json.gz')
json.dump({'bukhari':mb,'muslim':mm}, open('sharh/align_map.json','w'), ensure_ascii=False)
