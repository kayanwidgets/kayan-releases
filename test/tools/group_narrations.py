import sqlite3,re,collections
db=sqlite3.connect('/workspace/hadith/work/hadith.db')
DIAC=re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
def skel(s):
    s=DIAC.sub('',s or '').replace('\ufdfa',' ').replace('\ufd45',' ')
    s=re.sub('[إأآٱ]','ا',s).replace('ى','ي').replace('ة','ه')
    s=re.sub('[^\\w\u0621-\u064a]+',' ',s)
    return ' '.join(s.split())

db.execute("""create table if not exists narration_group(
  hadith_id text primary key,
  parent_id text not null,
  coll text not null,
  reason text)""")
db.execute("delete from narration_group")

for coll in ('muslim','bukhari'):
    vow=set(r[0] for r in db.execute("select hadith_id from tashkeel where coll=?",(coll,)))
    by_num=collections.defaultdict(list)
    for hid,num,mp in db.execute("select id,number,matn_plain from hadiths where coll=?",(coll,)):
        if num is not None: by_num[num].append((hid,mp))
    rows=[]
    for num,group in by_num.items():
        # a parent must be vowelized and have the longest matn among vowelized siblings
        parents=[(hid,mp) for hid,mp in group if hid in vow]
        if not parents: continue
        parent=max(parents,key=lambda x: len(skel(x[1]).split()))[0]
        for hid,mp in group:
            if hid==parent or hid in vow: continue
            rows.append((hid,parent,coll,'same printed number %s'%num))
    db.executemany("insert or ignore into narration_group(hadith_id,parent_id,coll,reason) values(?,?,?,?)",rows)
    print(coll,'grouped',len(rows))

db.commit()
for coll in ('muslim','bukhari'):
    tot=db.execute("select count(*) from hadiths where coll=?",(coll,)).fetchone()[0]
    g=db.execute("select count(*) from narration_group where coll=?",(coll,)).fetchone()[0]
    still=db.execute("""select count(*) from hadiths h where h.coll=?
      and not exists(select 1 from tashkeel t where t.hadith_id=h.id)
      and not exists(select 1 from narration_group g where g.hadith_id=h.id)""",(coll,)).fetchone()[0]
    print(coll,'total',tot,'grouped as extra narrations',g,'still unvowelized and ungrouped',still)
