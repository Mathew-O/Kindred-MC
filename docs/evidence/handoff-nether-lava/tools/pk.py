import gzip,re,sys,glob,collections
def load(side):
    out=[]
    for n in (1,2,3):
        f=glob.glob(f'paired-run-{side}-{n}-*/results-*.log.gz')[0]; d=collections.defaultdict(collections.Counter)
        for l in gzip.open(f,'rt',errors='replace'):
            m=re.search(r'\b(R[0-9a-f]{6,8}_\d)\b',l)
            if not m: continue
            p=m[1]; d[p]['any']+=1
            for k,r in PAT.items():
                if re.search(r,l): d[p][k]+=1
        out.append(d)
    return out
PAT={'walk to/way to portal':r'Walk to the portal|Make a way to the portal','into portal':r'Walk into the portal|F-25c6q1|F-25c6j7','turns back':r'turns back toward its Nether entry','home to portal':r'home for food to its portal|Back through the portal','stage End':r'goal at [^:]*: End: ','portal lit said':r"Nether portal is lit|lit a Nether portal"}
b,m=load('branch'),load('main')
P=set().union(*b,*m); print('players',len(P))
for k in PAT:
    B=[sum(1 for p in P if d[p][k]) for d in b]; M=[sum(1 for p in P if d[p][k]) for d in m]
    onlyb=[p for p in P if all(d[p][k] for d in b) and not any(d[p][k] for d in m)]; onlym=[p for p in P if all(d[p][k] for d in m) and not any(d[p][k] for d in b)]
    print(f'{k}: branch {B} main {M}; always on one side only: branch {onlyb} main {onlym}')
