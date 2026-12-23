import json,re,os,sqlite3,collections,sys

PAGE_DIR='/tmp/hw/pages/13253'
AR='٠١٢٣٤٥٦٧٨٩'
def ar2en(s): return ''.join(str(AR.index(c)) if c in AR else c for c in s)
pages=[]
for i in range(1,3000):
    p=os.path.join(PAGE_DIR,'%d.json'%i)
    if not os.path.exists(p): break
    pages.append(json.load(open(p,encoding='utf-8'))['text'])
text='\n'.join(pages)
print('pages',len(pages),'chars',len(text))

DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s).replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('صلى\\s+الله\\s+عليه\\s+وسلم|عليه\\s+السلام',' ',s)
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())

marks=[m for m in re.finditer(r'\n\s*([٠-٩\d]{1,4})\s*-\s*قوله',text)]
print('entries',len(marks))
entries=[]
for k,m in enumerate(marks):
    end=marks[k+1].start() if k+1<len(marks) else len(text)
    body=text[m.end():end]
    ci=body.find('قال الشيخ')
    if ci<0: ci=body.find('قال الشيّخ')
    if ci<0:
        entries.append((int(ar2en(m.group(1))), body, '')); continue
    entries.append((int(ar2en(m.group(1))), body[:ci], body[ci:]))
print('with commentary marker',sum(1 for e in entries if e[2]))

db=sqlite3.connect('/workspace/hadith/work/hadith.db')
rows=db.execute("select id,matn_plain from hadiths where coll='muslim' and length(matn_plain)>=20").fetchall()
idx=collections.defaultdict(set)
matns={}
for hid,mt in rows:
    w=skel(mt).split(); matns[hid]=set(w)
    for k in range(0,max(0,len(w)-3)):
        idx[' '.join(w[k:k+4])].add(hid)

ISNAD=re.compile('^(و?ح?دثنا|و?حدثني|أخبرنا|أخبرني|أنبأنا|عن )')
good=[];drop=collections.Counter()
for num,matn_part,comm in entries:
    if not comm: drop['no-commentary']+=1; continue
    cs=skel(comm)
    if ISNAD.match(cs[:20]): drop['commentary-is-isnad']+=1; continue
    mw=skel(matn_part).split()
    if len(mw)<3: drop['matn-too-short']+=1; continue
    cands=set()
    for k in range(0,min(4,len(mw)-3)):
        cands |= idx.get(' '.join(mw[k:k+4]), set())
    best=None
    for hid in cands:
        vs=matns[hid]
        ov=sum(1 for w in mw if w in vs)/len(mw)
        if ov>=0.9 and (best is None or ov>best[0]): best=(ov,hid)
    if not best: drop['no-matn-match']+=1; continue
    good.append((best[1],num,comm))
print('matched',len(good),'distinct hadiths',len({g[0] for g in good}),'drops',dict(drop))
if '--write' in sys.argv:
    out={}
    for hid,num,comm in good:
        t=re.sub(r'\s+',' ',comm).strip()
        if hid not in out or len(t)>len(out[hid][1]): out[hid]=(num,t)
    db.executemany("insert into sharh_extra(hadith_id,kind,sharh,source_ref,source,cover) values(?,?,?,?,?,?)",
        [(h,'maziri',t,str(n),'shamela:13253','0') for h,(n,t) in out.items()])
    db.commit()
    print('imported',len(out))
else:
    for h,n,c in good[:3]:
        print('---',h,'entry',n,re.sub(r'\s+',' ',c)[:150])
