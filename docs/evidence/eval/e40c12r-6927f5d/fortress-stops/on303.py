"""Seed 303 only: on the fortress or not, and how near a blaze spawner. First: python3 -I mca.py mca/303.mca (a kept r.0.-1.mca,
corpus-data-e40c3-1112); then on303.py 'con/*-303-*.txt'. Diagnosis only."""
import pickle,glob,sys
from rod import *
br,sp,pieces=pickle.load(open('mca/303.mca.pkl','rb')); BB=[b for k,_,_,c in pieces if 'fortress' in k for _,b in c]
def on(p): return any((p[0]+dx,p[1]-dy,p[2]+dz) in br for dy in (1,2) for dx in(0,) for dz in (0,))
def inside(p): return any(b[0]<=p[0]<=b[3] and b[1]<=p[1]<=b[4] and b[2]<=p[2]<=b[5] for b in BB)
def lowest(p): return None
if __name__=='__main__':
    tot=Counter()
    for v in visits(glob.glob(sys.argv[1])[0]):
        k=v.get('knew')
        if k is None: continue
        tk=v['tkf']; t0=v['tick']; Q=[(tk(i),p,fam(g)) for i,p,g in v['pos']]+[(v['endtick'],None,'')]
        first=None; ton=tin=0; spd=1e9; byb=Counter(); far=None; last=None; off=Counter(); tk0=tk(k); sn=0; lastp=None
        for (a,p,g),(b,_,_) in zip(Q,Q[1:]):
            dt=min(b-a,400); o=on(p); n=inside(p)
            if o and first is None: first=a-t0
            if o: ton+=dt; last=a-t0; byb[g]+=dt
            if n: tin+=dt
            elif first is not None: off[g]+=dt
            d=min(d3(p,s) for s in sp)
            if d<spd: spd=d; spa=a-t0
            lastp=p
        e=v.get('at') or lastp
        print(f"{v['who']:<7}#{v['n']} dur {v['endtick']-t0:>6} knew +{tk0-t0:<5} first on +{first} on {ton} in piece {tin} last on +{last}; nearest spawner {spd:.0f} at +{spa}; ends {e} on={on(e)} in={inside(e)} | {v['end'][6:50]}")
        print('      on by step:',byb.most_common(5)); print('      off after first on:',off.most_common(6))
