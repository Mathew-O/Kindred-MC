"""track.py RUN SEED PLAYER FROM TO : the places its steps were given at, one after another; the gaps and the drops"""
import os,sys,re,collections
sys.dont_write_bytecode=True; sys.path.insert(0,os.environ['GE1'])
from sleep import games
run,seed,p,a,b=sys.argv[1:6]; a,b=int(a),int(b)
for r,s,L,tick in games([run]):
    if s!=seed: continue
    T=[]
    for i,x in enumerate(L):
        m=re.match(p+r' (?:goal at (-?\d+) (-?\d+) (-?\d+): (.*))',x)
        if m and a<=tick(i)<=b: T.append((tick(i),tuple(int(v) for v in m.groups()[:3]),m[4].split(' - ')[-1]))
    print(p,len(T),'places from',T[0][:2],'to',T[-1][:2])
    kinds=collections.Counter(re.sub(r'-?\d+, ?-?\d+, ?-?\d+','@',k)[:48].split(':')[0] for _,_,k in T); print('  steps:',kinds.most_common(9))
    gaps=[]
    for (t,u,k),(t2,v,k2) in zip(T,T[1:]):
        ac=abs(u[0]-v[0])+abs(u[2]-v[2]); dy=v[1]-u[1]
        if ac>12 or abs(dy)>max(ac,1)+1 : gaps.append((t,u,v,'across %d'%ac,'%+d'%dy,k[:44]))
    print('  gaps/steep:',len(gaps)); [print('    ',g) for g in gaps[:24]]
