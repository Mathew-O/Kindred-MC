"""Cast steps and "Get out of the water" by turns: python3 -I cast_in_water.py RUN...  A run of a player's goals that name only those two,
no other goal over 200 ticks between them, all within 8 blocks of where it began, 6 changes or more. Minutes are the whole run's."""
import sys,re,math,collections
from pathlib import Path
E=Path(__file__).resolve().parents[1]; sys.path[:0]=[str(E.parents[2]/'tools'/'eval'),str(E/'e40c15')]
import stuck_by_change as T
tot=collections.Counter(); who=collections.defaultdict(set)
for run in sys.argv[1:]:
    for d in sorted(Path(run).iterdir()):
        if not (d/'eval-result.json').exists(): continue
        for n,p in T.players(d).items():
            G=p.goals; i=0
            k=lambda g:'W' if 'Get out of the water' in g else 'C' if ' - Cast: ' in g else None
            while i<len(G):
                if not k(G[i][2]): i+=1; continue
                j=i;last=i;sw=0
                while j+1<len(G) and math.dist(G[j+1][1],G[i][1])<=8 and not any(G[last][0]<x<=G[j+1][0] for x in p.deaths):
                    j+=1
                    if k(G[j][2]):
                        sw+=k(G[j][2])!=k(G[last][2]); last=j
                    elif G[j][0]-G[last][0]>200: break
                if sw>=6:
                    e=G[last+1][0] if last+1<len(G) else p.total
                    m=(e-G[i][0])/1200; seg=[g[2] for g in G[i:last+1]]
                    st=sum('stand in front of the frame site' in g for g in seg)
                    c=collections.Counter(re.sub(r'-?\d+(, -?\d+)*','N',g.split(' - ')[-1])[:45] for g in seg if k(g)=='C').most_common(2)
                    print(run,d.name,n,round(G[i][0]),G[i][1],f'{m:.1f} min {sw} changes, stand {st}',c)
                    key='stand' if st>=3 else 'other'; tot[run,key]+=m; who[key].add((run,d.name,n))
                    tot['all',key]+=m
                i=last+1
print(dict(tot)); print({k:len(v) for k,v in who.items()})
