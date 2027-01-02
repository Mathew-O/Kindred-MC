import re,glob,bisect,sys
tot=ev=allw=N=0; alld=0; rows=[]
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
        # runs of cave walks with nothing else between: whole time, and the stretches that go from outside into its own dug ground
        run=[]; 
        def close(run):
            global tot,ev,allw,alld,N
            w=sum(1 for r in run if r[1]=='COMPLETED')
            if not w: return
            N+=w; t0,t1=tick(run[0][0]),tick(run[-1][0]); 
            if t1-t0<6000: alld+=t1-t0
            P=[(i,b) for i,a,b,c in run if a=='P']
            for (i,q),(j,r) in zip(P,P[1:]):
                if not own(q,tick(i)) and own(r,tick(j)):
                    # until it is outside again, or the run ends
                    out=next((tick(m) for m,z in P if m>j and not own(z,tick(m))),t1); d=out-tick(i)
                    ev+=1; tot+=d; rows.append((f[4:-4],p,round(tick(i)),q,r,round(d)))
        for x in seq:
            cv=(x[1]=='P' and 'Explore the cave' in x[3]) or (x[1]!='P' and x[2]=='goto' and x[3].startswith('Explore the cave'))
            if cv: run.append(x)
            else:
                close(run); run=[x] if x[1]=='P' else []
        close(run)
print('completed cave walks',N,'minutes in runs of them',round(alld/1200,1)); print('outside -> own dug ground',ev,'minutes till outside again or the run ends',round(tot/1200,2))
for r in sorted(rows,key=lambda r:-r[5])[:12]: print(r)
