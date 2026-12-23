import json,re,sqlite3,glob
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s).replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())
words=set()
for f in glob.glob('/tmp/hw/pages/711/*.json'):
    words.update(skel(json.load(open(f,encoding='utf-8'))['text']).split())
print('book vocab',len(words))
miss=db.execute("""select h.matn_plain from hadiths h where h.coll='muslim'
  and not exists(select 1 from tashkeel t where t.hadith_id=h.id)""").fetchall()
hi=mid=lo=0
for (m,) in miss:
    w=skel(m or '').split()
    if not w:
        lo+=1; continue
    r=sum(1 for x in w if x in words)/len(w)
    if r>=0.9: hi+=1
    elif r>=0.6: mid+=1
    else: lo+=1
print('missing',len(miss),'covered>=0.9:',hi,'0.6-0.9:',mid,'<0.6:',lo)
