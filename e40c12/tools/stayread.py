import re,sys,json
from collections import Counter
f,p,a,b=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4]); n=int(sys.argv[5]) if len(sys.argv)>5 else 14
cur=0; c=Counter(); w=[]; ex={}
for l in open(f,errors='replace'):
    m=re.search(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)',l)
    if m: cur=int(m[1] or m[2] or m[3])
    if not a<=cur<=b: continue
    m=re.search(rf'\]: ((?:[\w-]+: )?(?:WAITING )?{p} .*)',l)
    if not m: continue
    t=m[1]
    if 'WAITING' in t: w.append((cur,t)); continue
    if ' goal at ' in t or 'planned a way' in t: continue
    k=re.sub(r'-?\d+(\.\d+)?','N',t)[:170]; c[k]+=1; ex[k]=t
for k,v in c.most_common(n): print('  %5d %s'%(v,ex[k][:260]))
for x in w[len(w)//2:len(w)//2+1]+w[-1:]: print('  W@%d %s'%(x[0],x[1][:900]))
