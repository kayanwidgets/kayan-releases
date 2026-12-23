import gzip,json,re,sqlite3,bisect,html
HARAKAT=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
MAP=str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ى':'ي','ئ':'ي','ؤ':'و','ة':'ه','ۃ':'ه','ک':'ك','ی':'ي'})
KEEP=re.compile('[^\u0621-\u064a]')
def norm(s): return KEEP.sub('', HARAKAT.sub('', s or '').translate(MAP))
cur=sqlite3.connect('app/src/main/assets/hadith.db').cursor()
B=json.load(gzip.open('sharh/sharh_bukhari.json.gz','rt',encoding='utf-8'))['entries']
M=json.load(gzip.open('sharh/sharh_muslim.json.gz','rt',encoding='utf-8'))['entries']
bd={e['num']:e['sharh'] for e in B}
mkeys=sorted(e['num'] for e in M); md={e['num']:e['sharh'] for e in M}

def strip_restatement(txt, tc):
    """drop the hadith text the commentary reprints before its own words"""
    m=re.search(r'قَ?وْ?لُ?هُ?', txt)
    if m and m.start()>60: return txt[m.start():].strip(), True
    return txt.strip(), False

def bukhari(num):
    cur.execute("SELECT id,number,kitab_title,bab_title,text FROM hadiths WHERE coll='bukhari' AND number=?",(num,))
    r=cur.fetchone()
    if not r: return None
    ent=bd.get(num)
    if not ent: return dict(r=r, sharh=None, label='غير متوفر', srcnum=num)
    body,cut=strip_restatement(ent, norm(r[4]))
    return dict(r=r, sharh=body, label=('فتح الباري — ابن حجر العسقلاني، شرح الحديث رقم '+str(num)), srcnum=num)

def muslim(abd):
    cur.execute("SELECT id,number,abd_baqi,kitab_title,bab_title,text FROM hadiths WHERE coll='muslim' AND abd_baqi=? LIMIT 1",(str(abd),))
    r=cur.fetchone()
    if not r: return None
    k=max([x for x in mkeys if x<=abd], default=None)
    if k is None: return dict(r=r, sharh=None, label='غير متوفر', srcnum=None)
    body=md[k].strip()
    body,cut=strip_restatement(body, norm(r[5]))
    lab='المنهاج شرح صحيح مسلم — النووي، شرح الحديث رقم '+str(k)
    if k!=abd: lab+=' (الشرح يبدأ من الحديث رقم '+str(k)+' ويشمل حديثنا رقم '+str(abd)+')'
    return dict(r=r, sharh=body, label=lab, srcnum=k)

def find(coll, frag, field='text'):
    cur.execute(f"SELECT number,abd_baqi FROM hadiths WHERE coll=? AND {field} LIKE ? LIMIT 1",(coll,'%'+frag+'%'))
    return cur.fetchone()

print('probe muslim famous:')
for f in ['إنما الأعمال بالنيات','من غشنا فليس منا','الدين النصيحة','لا يؤمن أحدكم حتى يحب لأخيه']:
    print(' ',f,'->',find('muslim',f))
print('probe bukhari famous:')
for f in ['إنما الأعمال بالنيات','من غشنا فليس منا','الطهور شطر الإيمان']:
    print(' ',f,'->',find('bukhari',f))

AR='٠١٢٣٤٥٦٧٨٩'
def ar(n): return ''.join(AR[int(c)] if c.isdigit() else c for c in str(n))
def trim(s,n):
    s=re.sub(r'\s+',' ',s or '').strip()
    return s if len(s)<=n else s[:n].rsplit(' ',1)[0]+' …'

items=[]
for n in (1,2,5027):
    items.append(('bukhari', n, bukhari(n)))
for a in (45,55,101):
    items.append(('muslim', a, muslim(a)))

rows=[]
for coll,key,d in items:
    r=d['r']
    rows.append(dict(
        title=('صحيح البخاري' if coll=='bukhari' else 'صحيح مسلم')+' — رقم '+ar(r[1] if coll=='bukhari' else key),
        sub=' · '.join(x for x in ((r[2],r[3]) if coll=='bukhari' else (r[3],r[4])) if x),
        hadith=trim(r[4] if coll=='bukhari' else r[5], 520),
        sharh=trim(d['sharh'], 1400) if d['sharh'] else None,
        label=d['label']))
    print('==',rows[-1]['title'],'|',rows[-1]['sub'])
    print('  hadith:',rows[-1]['hadith'][:120])
    print('  label :',d['label'])
    print('  sharh :',(rows[-1]['sharh'] or 'غير متوفر')[:200])
json.dump(rows, open('sharh/sample_rows.json','w'), ensure_ascii=False, indent=1)
