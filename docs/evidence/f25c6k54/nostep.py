"""F-25c6k54: minutes in which a climb had no step to give, a pickaxe in the bag, no water or lava at its side.
nostep.py GAMES BATCH EVAL_TOOLS. From the line "climb: no step from P" (F-25c4ib, builds from e40c21 on; said once a place in 1,200 ticks): from it until the player's next goal line
more than 4 blocks from P, at most 1,200 ticks; overlaps once. Official: the part inside the eval's stuck time."""
import sys,re,json,glob,collections
from pathlib import Path
sys.dont_write_bytecode=True; sys.path.insert(0,sys.argv[3])
import missed_stuck as M
from bisect import bisect_right
tot=collections.defaultdict(lambda:[0,0]); per=collections.defaultdict(lambda:[0,0,collections.Counter(),collections.Counter()])
for d in sorted(glob.glob(f'{sys.argv[1]}/{sys.argv[2]}/*/*/')):
    d=Path(d); s=d.name
    if not (d/'console.txt').exists(): continue
    r=json.load(open(d/'eval-result.json')); L=list(M.lines(d)); at=M.clock(L,r['ticksRun']); n=collections.Counter(t for t,_ in L); k=collections.Counter()
    W=collections.defaultdict(list); G=collections.defaultdict(list); N=collections.defaultdict(list); lat=collections.defaultdict(list); so=collections.Counter()
    for t,x in L:
        tk=at(t)+(at(t+1)-at(t))*k[t]/n[t]; k[t]+=1
        m=M.GOAL.match(x)
        if m:
            G[m[1]].append((tk,tuple(int(v) for v in m.groups()[1:4])))
            if re.search(r'out of the water|up for air|from under the water',m[5]): W[m[1]].append((tk,tuple(int(v) for v in m.groups()[1:4])))
            continue
        m=re.match(r'(\w+) digs \(diagnostic\): climb: no step from (-?\d+), (-?\d+), (-?\d+) \[(.*?)\], (.*?): (.*)',x)
        if m: N[m[1]].append((tk,(int(m[2]),int(m[3]),int(m[4])),m[5],m[6],m[7])); continue
        m=re.match(r'(\w+) leg still without headway .*? (\d+) ticks latched in all',x)
        if m: lat[m[1]].append((tk-(int(m[2])-so[m[1]]),tk)); so[m[1]]=int(m[2])
    for p,v in N.items():
        st=[(q['tick']-3600,q['tick']) for q in r['players'][p]['stuck']]+lat[p]; T=[g[0] for g in G[p]]; done=collections.defaultdict(set)
        for tk,P,lab,pick,why in v:
            kind=('pickaxe' if not pick.startswith('no') else 'none')+(', water or lava' if re.search(r'water|liquid|lava',why) or 'water' in lab and 'surface' not in lab or any(abs(a-tk)<=1200 and max(abs(i-j) for i,j in zip(q,P))<=4 for a,q in W[p]) else ', dry')
            i=bisect_right(T,tk); end=min(tk+1200,r['ticksRun'])
            for g in G[p][i:]:
                if g[0]>=end: break
                if max(abs(a-b) for a,b in zip(g[1],P))>4: end=g[0]; break
            if end<min(tk+1200,r['ticksRun']): kind+=', left within a minute'
            new=set(range(int(tk//20),int(end//20)+1))-set().union(*done.values()) if done else set(range(int(tk//20),int(end//20)+1))
            done[kind]|=new; o=sum(any(a<=q*20<e for a,e in st) for q in new)
            tot[kind][0]+=len(new)/60; tot[kind][1]+=o/60; z=per[s,p,kind]; z[0]+=len(new)/60; z[1]+=o/60; z[2][re.sub(r'-?\d+','#',lab)]+=len(new)/60; z[3][tuple(c//8*8 for c in P)]+=len(new)/60
for q,z in sorted(per.items(),key=lambda a:-a[1][0]):
    if q[2]=='pickaxe, dry' and z[0]>=1: print(*q,'min %.1f official %.1f'%(z[0],z[1]),[(a,round(b,1)) for a,b in z[2].most_common(2)],[(a,round(b,1)) for a,b in z[3].most_common(2)])
print({a:[round(x,1) for x in b] for a,b in tot.items()})
