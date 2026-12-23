import gzip,json,re,sqlite3,collections
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))
MARK=re.compile(r'قَ?وْ?لُ?هُ?')
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
B={e['num']:e['sharh'] for e in json.load(gzip.open('sharh/sharh_bukhari.json.gz','rt',encoding='utf-8'))['entries']}
M={e['num']:e['sharh'] for e in json.load(gzip.open('sharh/sharh_muslim.json.gz','rt',encoding='utf-8'))['entries']}
mk=sorted(M)
cur.execute("SELECT number,text FROM hadiths WHERE coll='bukhari'")
bk=cur.fetchall()
noent=[n for n,_ in bk if n not in B]
withq=[n for n,_ in bk if n in B and len(MARK.findall(B[n]))>0]
plain=[n for n,_ in bk if n in B and len(MARK.findall(B[n]))==0]
print(f'bukhari: {len(bk)} rows | entry present {len(bk)-len(noent)} | entry has قوله commentary {len(withq)} ({100*len(withq)/len(bk):.1f}%) | entry only restates hadith {len(plain)} | no entry {len(noent)}')
L=[len(B[n]) for n in withq]; L.sort()
print('   commentary length median', L[len(L)//2], 'p10', L[len(L)//10], 'p90', L[9*len(L)//10])
# muslim: for each row, covering block, does it contain a segment quoting our text?
cur.execute("SELECT number,abd_baqi,text FROM hadiths WHERE coll='muslim'")
ms=cur.fetchall()
import bisect
segc={}
def segs(k):
    if k not in segc:
        segc[k]=[(norm(s),s) for s in re.split(r'(?=قَ?وْ?لُ?هُ?)', M[k]) if s.strip()]
    return segc[k]
cov=0; blockonly=0; none=0
for num,ab,text in ms:
    if not ab: none+=1; continue
    a=int(re.match(r'\s*(\d+)',ab).group(1))
    i=bisect.bisect_right(mk,a)-1
    if i<0: none+=1; continue
    k=mk[i]; tc=norm(text)
    keys=[tc[j:j+22] for j in range(0,max(1,len(tc)-22),18)]
    hit=any(any(kk in sc for kk in keys) for sc,_ in segs(k))
    if hit: cov+=1
    else: blockonly+=1
print(f'muslim: {len(ms)} rows | segment quoting our hadith found {cov} ({100*cov/len(ms):.1f}%) | covering block but no matching segment {blockonly} | no block {none}')
