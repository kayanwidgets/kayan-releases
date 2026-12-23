import sqlite3,re,collections
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s or '').replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())
rows=db.execute("""select h.id,h.matn_plain,h.text,h.numbers_json,h.ref_number from hadiths h where h.coll='muslim'
  and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchall()
print('missing',len(rows))
b=collections.Counter()
for hid,mp,txt,nj,rn in rows:
    w=len(skel(mp).split())
    b['<5' if w<5 else '5-9' if w<10 else '10-19' if w<20 else '20+']+=1
print('word buckets',dict(b))
other={}
for hid,mp in db.execute("""select h.id,h.matn_plain from hadiths h where h.coll='muslim'
   and exists(select 1 from tashkeel t where t.hadith_id=h.id)"""):
    k=skel(mp)
    if len(k.split())>=3: other.setdefault(k,[]).append(hid)
same=0; diff=0
for hid,mp,txt,nj,rn in rows:
    k=skel(mp)
    if len(k.split())>=3 and k in other: same+=1
    else: diff+=1
print('missing whose matn equals another vowelized hadith:',same,'not:',diff)
print('numbers_json with >1 number:',sum(1 for r in rows if r[3] and ',' in str(r[3])))
