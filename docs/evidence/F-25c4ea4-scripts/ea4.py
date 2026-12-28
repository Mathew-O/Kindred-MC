"""F-25c4ea4, a read: holds at the crossing, how long they go on with no task on end, what stuck time and which meals come after 1,800 such ticks. ea4.py RUN_FOLDER... [-v]
A hold: its "crossing held N ticks ... ended" line. No task: from a line "crossing held: nothing to eat (...): Look for food before going through" (the hold's own words for none)
 (A) to the hold's next line with another step, or its end: as CrossingHold counts it, the night's shelter in between and all;
 (B) the same, cut also by any other step of its plan ("goal at" with other words) and by a skill ended that isn't that wait: none of any kind."""
import re,sys,collections
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent.parent/'eval/e40c15')); sys.dont_write_bytecode=True
import causes as C
from pathlib import Path
SEEDS=C.SEEDS; LIMIT=1800; NONE='Look for food before going through'; NAMES=('Kindred','Sol','Echo')
def holds(folder):
    import json
    total=json.loads((folder/'eval-result.json').read_text())['ticksRun']; raw=list(C.M.lines(folder)); tick=C.M.clock(raw,total)
    L=[(tick(t),x) for t,x in raw]; out=[]
    for p in NAMES:
        own=[(t,x) for t,x in L if x.startswith(p+' ') or re.match(r'F-[\w-]+: %s\b'%p,x)]
        for i,(t,x) in enumerate(own):
            m=re.match(p+r' crossing held (\d+) ticks, (\d+) by day, (\d+) with no task; ended: (.*?); food (\d+), (\d+) to eat, ate (.*) \(F-25c4ea1',x)
            if not m: continue
            a=t-int(m[1]); h=dict(p=p,a=a,b=t,ticks=int(m[1]),lit=int(m[2]),idle=int(m[3]),end=m[4],ate=m[7],A=[],B=[],meals=[],day=0)
            runA=runB=None
            for t2,y in own:
                if t2<a-40 or t2>t: continue
                g=re.match(p+r' crossing held: (?:nothing to eat|.*?) ?\(food.*?\): (.*?) \(F-25c6j1\)',y)
                goal=re.match(p+r' goal at \S+ \S+ \S+: (.*)',y)
                if g:
                    if g[1]==NONE:
                        runA=t2 if runA is None else runA; runB=t2 if runB is None else runB
                    else:
                        for k,r in(('A',runA),('B',runB)):
                            if r is not None: h[k].append((r,t2))
                        runA=runB=None
                elif runB is not None and (goal and NONE not in goal[1] or re.match(p+r' native_\w+ (COMPLETED|BLOCKED|CANCELLED|FAILED)',y) and NONE not in y):
                    h['B'].append((runB,t2)); runB=None
                if ' native_eat COMPLETED' in y: h['meals'].append(t2)
            for k,r in(('A',runA),('B',runB)):
                if r is not None: h[k].append((r,t))
            out.append(h)
    return out
if __name__=='__main__':
    tot=collections.Counter(); per=collections.defaultdict(collections.Counter)
    for run in [a for a in sys.argv[1:] if a!='-v']:
        for s in SEEDS:
            f=Path(run)/s; H=holds(f); P=C.read(f); tot['games']+=1; key=Path(run).name+' '+s
            tot['stuck']+=sum(r[4] for r in P)
            for h in H:
                tot['holds']+=1; tot['held']+=h['ticks']; tot['idle said']+=h['idle']; tot['hungry']+=h['end'].startswith('let through hungry'); tot['meals']+=len(h['meals'])
                inside=0
                for c,p,a,b,m,_ in P:
                    if p==h['p'] and b>a: inside+=m*max(0,min(b,h['b'])-max(a,h['a']))/(b-a)
                tot['stuck in holds']+=inside
                for k in 'AB':
                    tot['idle '+k]+=sum(y-x for x,y in h[k])
                    cut=next((x+LIMIT for x,y in h[k] if y-x>=LIMIT),None)
                    if cut is None: continue
                    tot['cut '+k]+=1; tot['ticks gone '+k]+=h['b']-cut
                    gone=sum(m*max(0,min(b,h['b'])-max(a,cut))/(b-a) for c,p,a,b,m,_ in P if p==h['p'] and b>a); lost=sum(x>cut for x in h['meals'])
                    tot['stuck gone '+k]+=gone; tot['meals lost '+k]+=lost; per[key]['stuck gone '+k]+=gone; tot['night '+k]+=cut%24000>=12000
                    if '-v' in sys.argv: print(k,key,h['p'],'hold',h['a'],'to',h['b'],'cut',cut,'day-tick',cut%24000,'stuck gone %.1f'%gone,'meals',len(h['meals']),'lost',lost,h['end'][:50])
    for k,v in tot.items(): print('%-16s %.1f'%(k,v))
    for k in 'AB': print(k,'stuck minutes gone a game %.2f; of meals %d lost of %d'%(tot['stuck gone '+k]/tot['games'],tot['meals lost '+k],tot['meals']))
    print({g:round(c['stuck gone A'],1) for g,c in per.items()})
