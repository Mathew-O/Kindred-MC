"""e40c19: each stuck stay's parts with the steps that filled it. python3 parts.py RUN OUT.json (RUN: one folder a seed)."""
import sys,re,collections,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[5]/'tools'/'eval'))
import stuck_by_change as S
N=lambda s:re.sub(r'\(tried.*?\)','',re.sub(r'-?\d+','N',s)).strip()[:80]
out=[]
for d in sorted(p for p in Path(sys.argv[1]).iterdir()):
    P=S.players(d)
    for st in S.stays(d):
        p=P[st['who']]
        for cause,a,b,m in st['parts']:
            c=collections.Counter(); pos=None
            for g,n in zip(p.goals,p.goals[1:]+[(p.total,0,'')]):
                x=min(n[0],b)-max(g[0],a)
                if x>0: c[N(g[2])]+=x; pos=pos or g[1]
            out.append(dict(seed=d.name,who=st['who'],stay=st['start'],a=a,b=b,m=round(m,2),cause=cause,pos=pos,top=c.most_common(3)))
json.dump(out,open(sys.argv[2],'w'))
print(len(out),sum(o['m'] for o in out))
import itertools
for k,g in itertools.groupby(out,key=lambda o:(o['seed'],o['who'],o['stay'])):
    g=list(g)
    if sum(o['m'] for o in g)>3.05:
        print('##',*k,round(sum(o['m'] for o in g),1))
        for o in g: print('  ',int(o['a']),int(o['b']),o['m'],o['pos'],' | '.join(f'{v:.0f} {q}' for q,v in o['top']))
