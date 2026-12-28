"""The nights a bed stayed in the pack for 'a way in' or 'nowhere beside it': kept.py RUN ..."""
from pathlib import Path
import sys,re,glob,json,collections
sys.dont_write_bytecode=True; sys.path[:0]=[str(Path(__file__).resolve().parent),str(Path(__file__).resolve().parents[1]/'eval'/'deaths-reached'/'scripts')]
from facts import NAMES
from slept import days,games
rows=[]
def table(runs):
    for r,s,L,tick in games(runs):
        ns,end=days(L,tick); seen=collections.OrderedDict(); dead=collections.defaultdict(list)
        for i,x in enumerate(L):
            m=re.match(r"(%s) died at (-?\d+, -?\d+, -?\d+): (.*?) \(tick (\d+), (.*)"%"|".join(NAMES),x)
            if m: dead[m[1]].append((int(m[4]),m[3],m[5]))
            m=re.match(r"F-25c4ge1: (\w+) at (-?\d+), (-?\d+), (-?\d+) keeps its bed in its pack tonight: (.*) \(tick (\d+)\)",x)
            if not m: continue
            t=int(m[6]); n=next((k for k,(z,d,stop,sl,full) in enumerate(ns) if z+12000<=t<z+24000),None)
            seen.setdefault((m[1],n),[]).append((t,(int(m[2]),int(m[3]),int(m[4])),m[5]))
        reps=[]
        for f in glob.glob(f'{r}/{s}/{s}/replays/world/*/replay.json'):
            j=json.load(open(f)); reps.append((j['player'] if isinstance(j.get('player'),str) else f.split('/')[-2].rsplit('-',1)[0],j['tick'],j.get('kind'),f.split('/')[-2]))
        for (p,n),v in seen.items():
            w=[x for x in v if 'a way in at' in x[2] or 'nowhere beside' in x[2]]
            if not w or n is None: continue
            z,dusk,stop,sl,full=ns[n]
            rows.append(dict(run=r,s=s,p=p,n=n+1,dusk=dusk,stop=stop,slept=sl,first=w[0][0],why='/'.join(sorted({'way in' if 'way in' in x[2] else 'nowhere' for x in w})),also=sorted({re.sub(r'-?\d+(, -?\d+)*','#',x[2])[:44] for x in v if x not in w}),
                at=w[0][1],lines=[(t,a,q) for t,a,q in w],died=[(q,d[0],d[1],d[2]) for q in NAMES for d in dead[q] if w[0][0]<=d[0]<stop],reps=[(t-w[0][0],k,name) for q,t,k,name in reps if q==p and dusk-1500<=t<=stop]))
    return rows
if __name__=='__main__':
    for r in table(sys.argv[1:]):
        print(r['run'],r['s'],r['p'],'night',r['n'],'| from',r['first']-r['dusk'],'after dusk, left',r['stop']-r['first'],'| SLEPT' if r['slept'] else '|','|',r['why'],'|',r['at'],'| also',r['also'],'| died',[(d[0],d[1]-r['first'],d[2]) for d in r['died']],'| kept',r['reps'])
    by=collections.defaultdict(list)
    for r in rows: by[r['run']].append(r)
    for k,v in by.items():
        u=[r for r in v if not r['slept']]
        print(k,len(v),'player-nights,',collections.Counter(r['why'] for r in v),'slept by another or later',len(v)-len(u),'| of the unslept: game nights',len({(r['s'],r['n']) for r in u}),'deaths of anyone',len({(r['s'],d[0],d[1]) for r in u for d in r['died']}),'of the bed holder',sum(d[0]==r['p'] for r in u for d in r['died']),'minutes left',round(sum({(r['s'],r['n']):r['stop']-r['first'] for r in u}.values())/1200))
