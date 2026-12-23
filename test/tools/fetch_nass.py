import json,os,re,sys,html,time,threading,queue
import urllib.request
UA="Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
BOOK=sys.argv[1]; START=int(sys.argv[2]); END=int(sys.argv[3]); WORKERS=int(sys.argv[4]) if len(sys.argv)>4 else 4
BUDGET=float(sys.argv[5]) if len(sys.argv)>5 else 85
OUT=f'/tmp/hw/pages/{BOOK}'
os.makedirs(OUT,exist_ok=True)
q=queue.Queue()
for p in range(START,END+1):
    path=f'{OUT}/{p}.json'
    if not os.path.exists(path): q.put(p)
t0=time.time(); ok=[0]; fail=[0]; lock=threading.Lock()

def nass_text(h):
    i=h.find('class="nass"')
    if i<0: return ''
    j=h.find('class="pager"',i)
    seg=h[i:j] if j>i else h[i:i+40000]
    seg=re.sub(r'<script.*?</script>','',seg,flags=re.S)
    seg=re.sub(r'<[^>]+>',' ',seg)
    seg=html.unescape(seg)
    seg=re.sub(r'\s+',' ',seg).strip()
    return seg

def work():
    while True:
        try: p=q.get_nowait()
        except queue.Empty: return
        if time.time()-t0>BUDGET: return
        try:
            req=urllib.request.Request(f'https://shamela.ws/book/{BOOK}/{p}',headers={'user-agent':UA})
            h=urllib.request.urlopen(req,timeout=20).read().decode('utf-8','ignore')
            txt=nass_text(h)
            meta={}
            m=re.search(r'data-page-num="(\d+)"',h)
            if m: meta['page']=m.group(1)
            with lock:
                if txt:
                    json.dump({'meta':json.dumps(meta,ensure_ascii=False),'text':txt},open(f'{OUT}/{p}.json','w'),ensure_ascii=False)
                    ok[0]+=1
                else: fail[0]+=1
        except Exception:
            with lock: fail[0]+=1
ths=[threading.Thread(target=work) for _ in range(WORKERS)]
[t.start() for t in ths]; [t.join() for t in ths]
print(f'{BOOK} ok={ok[0]} fail={fail[0]} elapsed={time.time()-t0:.0f}s files={len(os.listdir(OUT))}')
