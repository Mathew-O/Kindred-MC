import sys,re,glob,collections
from ep import load
a,s,p,t0,t1=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),int(sys.argv[5])
L,tick=load(glob.glob(f'z{a}/{s}/*/console.txt')[0]); w=collections.defaultdict(collections.Counter); c=pt=None
for i,l in enumerate(L):
    m=re.match(p+r' goal at (\S+) (\S+) (\S+): (.*)',l)
    if m:
        t=tick(i)
        if c and t0<=t<=t1: w[c[0]][c[1]]+=t-pt
        c=((int(m[1])//8*8,int(m[2])//8*8,int(m[3])//8*8,t//3000*3000),re.sub(r'-?\d+(\.\d+)?','#',re.sub(r'.* - ','',re.sub(r' \(tried.*','',m[4])))[:44]); pt=t
for k,v in sorted(w.items(),key=lambda kv:(kv[0][3],-sum(kv[1].values()))):
    if sum(v.values())>300: print(k[3],'about',k[:3],sum(v.values()),v.most_common(4))
