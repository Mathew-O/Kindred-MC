import re,sys
f,p,secs=sys.argv[1],sys.argv[2],int(sys.argv[3])
L=open(f,errors='replace').read().split('\n')
i=max(k for k,l in enumerate(L) if f'{p} died at' in l)
TS=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\]')
def sec(l):
    m=TS.match(l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
t=sec(L[i]); out=[]
for k in range(i,0,-1):
    s=sec(L[k])
    if s is not None and s<t-secs: break
    if p in L[k] and not re.search(r'look planned|\[\+_|record written',L[k]): out.append(L[k][11:300])
seen=set()
for l in reversed(out):
    key=re.sub(r'-?\d+(\.\d+)?','#',l)
    if key in seen: continue
    seen.add(key); print(l)
