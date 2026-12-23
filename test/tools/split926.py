import sqlite3,re,collections
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s or '').replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())
rows=db.execute("""select h.id,h.number,h.matn_plain from hadiths h where h.coll='muslim'
  and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchall()
sib=collections.defaultdict(list)
for hid,num,mp in db.execute("""select h.id,h.number,h.matn_plain from hadiths h where h.coll='muslim'"""):
    sib[num].append(hid)
vow=set(r[0] for r in db.execute("select hadith_id from tashkeel where coll='muslim'"))
with_sibling=0; alone=0
long_with=0; long_alone=0
for hid,num,mp in rows:
    others=[x for x in sib.get(num,[]) if x!=hid and x in vow]
    w=len(skel(mp).split())
    if others: with_sibling+=1
    else: alone+=1
    if w>=20:
        if others: long_with+=1
        else: long_alone+=1
print('missing',len(rows))
print('has a vowelized sibling under the same printed number:',with_sibling,'| alone:',alone)
print('of the 20+ word matns:',long_with,'have a vowelized sibling,',long_alone,'alone')
