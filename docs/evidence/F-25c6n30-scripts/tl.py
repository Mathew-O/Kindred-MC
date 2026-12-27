import sys,re,glob
from ep import load
a,s,p,t0,t1=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),int(sys.argv[5]); step=int(sys.argv[6]) if len(sys.argv)>6 else 0
L,tick=load(glob.glob(f'z{a}/{s}/*/console.txt')[0]); last=None;n=0;buf=[];lt=0
for i,l in enumerate(L):
    m=re.match(r'(?:F-\S+ )?'+p+r'\b(.*)',l)
    if not m or 'asked again' in l or 'record written' in l: continue
    t=tick(i)
    if not t0<=t<=t1: continue
    k=re.sub(r'-?\d+(\.\d+)?','#',l)
    if k in buf: n+=1; continue
    buf=(buf+[k])[-(step or 6):]
    if n: print('      ...',n,'repeats'); n=0
    print(t,l[:300])
