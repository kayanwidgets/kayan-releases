import gzip,json,re,sqlite3,collections,html
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))
MARK=re.compile(r'قَ?وْ?لُ?هُ?\s*:?')
def segments(text):
    idx=[m.start() for m in MARK.finditer(text)]
    out=[]
    for k,st in enumerate(idx):
        end=idx[k+1] if k+1<len(idx) else len(text)
        out.append(text[st:end].strip())
    return out or [text]
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
B=json.load(gzip.open('sharh/sharh_bukhari.json.gz','rt',encoding='utf-8'))['entries']
M=json.load(gzip.open('sharh/sharh_muslim.json.gz','rt',encoding='utf-8'))['entries']
bd={e['num']:e['sharh'] for e in B}; mn=sorted(e['num'] for e in M); md={e['num']:e['sharh'] for e in M}
def pick_seg(segs, tc):
    best=None
    for s in segs:
        sc=norm(s); hits=0
        for i in range(0,max(1,len(tc)-28),20):
            if tc[i:i+28] and tc[i:i+28] in sc: hits+=1
        if hits and (best is None or hits>best[0]): best=(hits,s)
    return best[1] if best else None
def get(coll,num):
    cur.execute("SELECT id,number,abd_baqi,kitab_title,bab_title,text,matn_display FROM hadiths WHERE coll=? AND number=? LIMIT 1",(coll,num))
    return cur.fetchone()
out=[]
for coll,nums in (('bukhari',[1,2,5027]),):
    for n in nums:
        r=get(coll,n)
        if not r: print('missing',coll,n); continue
        tc=norm(r[5]); ent=bd.get(n)
        if ent is None: out.append((coll,r,None,'غير متوفر')); continue
        segs=segments(ent); s=pick_seg(segs,tc)
        out.append((coll,r,s,'مقطع الشرح الموثّق بنص الحديث' if s else 'شرح الموضع من فتح الباري', ent))
for coll,r,s,kind,ent in out:
    print('='*20,coll,r[1],'|',r[3],'/',r[4])
    print('HADITH:',r[5][:160].replace('\n',' '))
    print('KIND:',kind)
    print('SHARH:',(s or ent)[:300].replace('\n',' '))
    print()
