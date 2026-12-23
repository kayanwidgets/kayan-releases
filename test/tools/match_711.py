import json,re,sqlite3,collections,sys,os

PAGE_DIR='/tmp/hw/pages/711'
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s).replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('صلى\\s+الله\\s+عليه\\s+وسلم|عليه\\s+السلام',' ',s)
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())

pages=[]
for i in range(1,4000):
    p=os.path.join(PAGE_DIR,'%d.json'%i)
    if not os.path.exists(p): break
    pages.append(json.load(open(p,encoding='utf-8'))['text'])
print('pages',len(pages))
text='\n'.join(pages)
print('chars',len(text))

# page-level index on 6-word skeleton shingles
idx=collections.defaultdict(set)
for pi,t in enumerate(pages):
    w=skel(t).split()
    for k in range(0,max(0,len(w)-5)):
        idx[' '.join(w[k:k+6])].add(pi)

miss=db.execute("""select h.id,h.matn_plain from hadiths h where h.coll='muslim'
  and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchall()
print('missing',len(miss))

def loose_regex(matn):
    w=skel(matn).split()
    if len(w)<4: return None
    parts=[]
    for word in w:
        letters=[c for c in word if not DIAC.match(c)]
        if not letters: continue
        parts.append('[\\u0610-\\u061a\\u064b-\\u065f\\u0670\\u06d6-\\u06ed\\u0640]*'.join(map(re.escape,letters)))
    return '[^\\w\u0621-\u064a]{0,4}'.join(parts)

ok=[];fail=0
for hid,matn in miss:
    if not matn: fail+=1; continue
    pat=loose_regex(matn)
    if not pat: fail+=1; continue
    w=skel(matn).split()
    cands=set()
    for k in range(0,min(3,len(w)-5)):
        cands |= idx.get(' '.join(w[k:k+6]), set())
    found=None
    for pi in sorted(cands):
        m=re.search(pat, pages[pi])
        if m:
            found=(pi,m.group(0).strip()); break
    if found: ok.append((hid,found[1]))
    else: fail+=1
print('matched',len(ok),'failed',fail)
if '--write' in sys.argv:
    db.executemany("insert into tashkeel(hadith_id,coll,matn,src,ref) values(?,?,?,?,?)",
      [(h,'muslim',t,'صحيح مسلم - ط التركية (١٣٣٤هـ، مشكول)', '') for h,t in ok])
    db.commit()
    print('muslim tashkeel', db.execute("select count(*) from tashkeel where coll='muslim'").fetchone()[0])
    print('still missing', db.execute("""select count(*) from hadiths h where h.coll='muslim'
      and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchone()[0])
else:
    for h,t in ok[:3]: print('---',h,t[:130])
