import re,glob,bisect,sys
tot=ev=allw=0; alld=0; rows=[]
for f in sorted(glob.glob('c15/*.txt')):
    L=open(f,errors='replace').read().split('\n')
    T=[(i,int(m[1])) for i,l in enumerate(L) for m in [re.search(r'(?:at tick |\(tick )(\d+)',l)] if m]
    mono=[];hi=-1
    for i,t in T:
        if hi<=t<hi+4000 or hi<0: mono.append((i,t)); hi=t
    xi=[i for i,_ in mono]
    def tick(i):
        k=bisect.bisect(xi,i)
        if k==0: return mono[0][1]
        if k==len(xi): return mono[-1][1]
        (a,s),(b,e)=mono[k-1],mono[k]; return s+(e-s)*(i-a)/(b-a)
    for p in('Sol','Echo','Kindred'):
        dug={}; pos=None; cave=None
        seq=[]
        for i,l in enumerate(L):
            m=re.search(r'\]: '+p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m:
                pos=(int(m[1]),int(m[2]),int(m[3])); seq.append((i,'P',pos,m[4])); continue
            m=re.search(r'\]: '+p+r' native_(\w+) (COMPLETED|BLOCKED|CANCELLED|FAILED)[^\[]*\[(.*)\]',l)
            if m:
                c=re.search(r'(?:clear|dig|mine|Mine[^:]*:?) (-?\d+), (-?\d+), (-?\d+)',m[3])
                if m[1]=='break' and m[2]=='COMPLETED' and c: dug[tuple(int(c[k]) for k in(1,2,3))]=tick(i)
                seq.append((i,m[2],m[1],m[3]))
        def own(q,t):
            return any(0<=t-dug.get((q[0]+dx,q[1]+dy,q[2]+dz),-1e9)<12000 for dx in(-1,0,1) for dz in(-1,0,1) for dy in(0,1))
        last=None; start=None; prev=None
        for k,(i,a,b,c) in enumerate(seq):
            if a=='P':
                if last is not None:
                    # first place said after a cave walk ended
                    s,e,frm=last; d=tick(e)-tick(s)
                    if d<1200:
                        allw+=1; alld+=d
                        if frm and own(b,tick(e)) and not own(frm,tick(s)):
                            ev+=1; tot+=d; rows.append((f[4:-4],p,round(tick(e)),frm,b,round(d)))
                    last=None
                prev=b; start=i
            elif b=='goto' and c.startswith('Explore the cave'):
                if a=='COMPLETED': last=(start or i,i,prev)
                start=i
            else: start=i
print('cave walks timed',allw,'min',round(alld/1200,1)); print('from outside into its own dug ground',ev,'min',round(tot/1200,2),'there and back',round(2*tot/1200,2))
from collections import Counter
print(Counter((r[0],r[1]) for r in rows)); 
for r in rows[:25]: print(r)
