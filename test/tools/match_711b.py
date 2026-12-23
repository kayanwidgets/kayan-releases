import json,re,sqlite3,collections,sys,os

PAGE_DIR='/tmp/hw/pages/711'
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC='[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]'
DIACRE=re.compile(DIAC)
def skel(s):
    s=DIACRE.sub('',s).replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())

pages=[]
for i in range(1,3000):
    p=os.path.join(PAGE_DIR,'%d.json'%i)
    if not os.path.exists(p): break
    pages.append(json.load(open(p,encoding='utf-8'))['text'])
text='\n'.join(pages)
print('pages',len(pages),'chars',len(text))

idx=collections.defaultdict(set)
for pi,t in enumerate(pages):
    w=skel(t).split()
    for k in range(0,max(0,len(w)-3)):
        idx[' '.join(w[k:k+4])].add(pi)

def word_pat(w):
    letters=[c for c in w if not DIACRE.match(c)]
    return DIAC+'*'.join(map(re.escape,letters))

miss=db.execute("""select h.id,h.matn_plain from hadiths h where h.coll='muslim'
  and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchall()

ok=[];drop=collections.Counter()
for hid,matn in miss:
    w=skel(matn or '').split()
    if len(w)<5:
        drop['short']+=1; continue
    head=w[:4]; tail=w[-3:]
    pat=('[^\\w\u0621-\u064a]{0,40}').join(word_pat(x) for x in head)
    pat+='.{0,2500}?'
    pat+=('[^\\w\u0621-\u064a]{0,40}').join(word_pat(x) for x in tail)
    cands=set()
    for k in range(0,min(3,len(w)-3)):
        cands|=idx.get(' '.join(w[k:k+4]),set())
    best=None
    for pi in sorted(cands):
        m=re.search(pat,pages[pi],re.S)
        if not m: continue
        span=m.group(0)
        sw=skel(span).split()
        ratio=len(sw)/len(w)
        if 0.7<=ratio<=1.5:
            best=(pi,span); break
    if best: ok.append((hid,best[1]))
    else: drop['no-span']+=1
print('matched',len(ok),'dropped',dict(drop))
if '--write' in sys.argv:
    db.executemany("insert into tashkeel(hadith_id,coll,matn,src,ref) values(?,?,?,?,?)",
      [(h,'muslim',re.sub(r'\s+',' ',t).strip(),'صحيح مسلم - ط التركية (١٣٣٤هـ، مشكول)','') for h,t in ok])
    db.commit()
    print('muslim tashkeel',db.execute("select count(*) from tashkeel where coll='muslim'").fetchone()[0])
    print('still missing',db.execute("""select count(*) from hadiths h where h.coll='muslim'
      and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchone()[0])
else:
    for h,t in ok[:3]: print('---',h,re.sub(r'\s+',' ',t)[:140])
