import re,sys,math
for f in sys.argv[1:]:
    L=[l for l in open(f,errors='replace') if 'Undercroft' in l]
    k=max([i for i,l in enumerate(L) if 'Life look (Undercroft)' in l] or [-1]); 
    if k<0: continue
    a=max(i for i,l in enumerate(L[:k]) if 'Allocated Undercroft' in l); L=L[a:k+1]
    T=[(i,int(m[1])) for i,l in enumerate(L) for m in [re.search(r'(?:at tick |\(tick )(\d+)',l)] if m]
    end=int(re.search(r'at (\d+) ticks',L[-1])[1])
    s=next(i for i,l in enumerate(L) if 'goal at' in l)
    # ticks known at "asked again"; the end known by the verdict
    def tick(i):
        lo=[t for t in T if t[0]<=i]; hi=[t for t in T if t[0]>=i]
        if lo and hi:
            (p,u),(q,v)=lo[-1],hi[0]; return u if p==q else u+(v-u)*(i-p)/(q-p)
        return (lo or hi)[-1 if lo else 0][1]
    t0=tick(s); o=None; up=out=None; tops=[]
    for i,l in enumerate(L):
        m=re.search(r'Undercroft goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if not m: continue
        p=tuple(int(m[j]) for j in (1,2,3)); o=o or p
        if p[1]>=o[1]+10:
            if up is None: up=tick(i)-t0
            if out is None and math.hypot(p[0]-o[0],p[2]-o[2])>=28: out=(tick(i)-t0,m[4][-45:])
        tops.append(p[1]-o[1])
    downs=sum(1 for a,b in zip(tops,tops[1:]) if a>=8 and b<8)
    print(f.split('/')[-1],'verdict at',end,'| up at',up and round(up),'| 28 out, any words, at',out and (round(out[0]),out[1]),'| back down',downs)
