import gzip,re,sys
f,line,p,secs=sys.argv[1],int(sys.argv[2]),sys.argv[3],int(sys.argv[4])
L=gzip.open(f,'rt',errors='replace').read().split('\n')
TS=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\]')
def sec(l):
    m=TS.match(l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
t=sec(L[line]); out=[]
for k in range(line,max(0,line-30000),-1):
    s=sec(L[k])
    if s is not None and s<t-secs: break
    if p in L[k] and not re.search(r'look planned|hungry look|\[\+_',L[k]): out.append(L[k][:330])
seen=set()
for l in reversed(out):
    key=re.sub(r'^\[[^]]*\] ','',l); key=re.sub(r'-?\d+(\.\d+)?','#',key)
    if key in seen: continue
    seen.add(key); print(l)
