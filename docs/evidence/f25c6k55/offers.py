"""F-25c6k55: each farther start offered (F-25c6k24): how it ended, what the walk said, and the time till the next dig, climb or way in. offers.py GAMES OUT.json BATCH ... (GAMES/BATCH/SEED/), then summary.py OUT.json"""
import sys,json,re,math,collections
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[3]/'tools'/'eval'))
import shut_in_minutes as I; U=I.U
CH=re.compile(r'(Echo|Sol|Kindred) farther start for its dig down to the portal: chosen (-?\d+), (-?\d+), (-?\d+), ([\d.]+) from the nearest water mark, ([\d.]+) across and (-?\d+) over the portal at (-?\d+), (-?\d+), (-?\d+), number (\d+)')
WORK=re.compile(r'native_(break|place|pillar|bridge|stairs?|climb|dig)\w* COMPLETED')
def pt(s): return tuple(int(x) for x in re.findall(r'-?\d+',s)[:3])
out=[]
for b in sys.argv[3:]:
  for f in sorted((Path(sys.argv[1])/b).iterdir()):
    if not (f/'eval-result.json').exists() or not re.search('farther start for its dig down to the portal: chosen',(f/'console.txt').read_text(errors='replace')): continue
    r=json.loads((f/'eval-result.json').read_text()); total=r['ticksRun']; raw=list(U.C.M.lines(f)); k=U.C.M.clock(raw,total); lines=[(k(t),x) for t,x in raw]
    loops=U.circle_spans(f,r['players']); missed=[s for s in U.C.M.read(f)[1] if s['missed']]
    for name,rec in r['players'].items():
        if not any(CH.search(x) and CH.search(x)[1]==name for _,x in lines): continue
        p=U.C.Player(f,name,rec,lines,total); pieces=p.pieces(); mine=[(s['start'],s['end'],s['minutes']-s['counted']) for s in missed if s['player']==name]
        counted=[(a,z,min(1,m*1200/max(1,z-a))) for a,z,m in pieces+mine]+loops[name]
        under={s:q for s,_,q in U.stays(p.goals,p.deaths,total)}; fourth=[]
        for s,m,_,_ in U.fourth(p.goals,p.deaths,total,counted):
            w=sum(z-a for a,z,_ in under[s]); fourth+=[(a,z,m*(z-a)/w) for a,z,_ in under[s]]
        stuck=pieces+mine+[(a,z,(z-a)/1200) for a,z,_ in loops[name]]+fourth
        L=[(i,t,x) for i,(t,x) in enumerate(lines) if re.search(rf'\b{name}\b',x) or 'No route from' in x]
        idx=[j for j,(i,t,x) in enumerate(L) if (m:=CH.search(x)) and m[1]==name]
        for n,j in enumerate(idx):
            t0=L[j][1]; m=CH.search(L[j][2]); S=tuple(map(int,m.groups()[1:4])); portal=(int(m[8]),int(m[9]),int(m[10]))
            at=next((g[1] for g in reversed(p.goals) if g[0]<=t0),None)
            end='open'; te=total; near=None; nr=[]; fut=0; done=0; blocked=[]; wat=0
            for i,t,x in L[j+1:]:
                g=re.search(r'dry start for its dig down to the portal: (-?\d+, -?\d+, -?\d+) at (.*?), (reached.*|refused|not got back to|left:.*?) \(F',x)
                if g and name in x and pt(g[1])==S: end=g[3]; te=t; feet=pt(g[2]); near=math.dist(feet,S) if len(feet)==3 else None; break
                if re.search(rf'\b{name} died',x) : end='died'; te=t; break
                c=CH.search(x)
                if c and c[1]==name: end='next chosen'; te=t; break
                q=re.search(r'No route from (-?\d+, -?\d+, -?\d+) .*? toward (-?\d+, -?\d+, -?\d+) \(expanded (\d+), standing (\w+); the goal standable (\w+)',x)
                if q and pt(q[2])==S: nr.append((int(q[3]),q[5],pt(q[1])))
                if name in x and f'toward {S[0]}, {S[1]}, {S[2]}' in x and 'futile' in x: fut+=1
                if name in x and 'Back to dry ground to dig down to the portal]' in x:
                    if 'COMPLETED' in x: done+=1
                    else: blocked.append(re.sub(r'.*native_goto (\w+:? ?.*?) \[Back.*',r'\1',x)[:90])
                if name in x and re.search('under water|breath for its way',x): wat+=1
            # till the next real step after the offer
            nxt=next(((t,x) for i,t,x in L[j+1:] if name in x and (WORK.search(x) and not re.search('table|torch|Hole up|Take cover|furnace|bed|shelter|night|food|eat',x,re.I) or 'died' in x or 'native_enter_portal' in x)),(total,'end'))
            tn=nxt[0]
            st=sum(v*I.within(a,z,[(t0,tn,0)]) for a,z,v in stuck)
            out.append(dict(batch=b,seed=f.name,who=name,t0=round(t0),start=S,at=at,portal=portal,num=int(m[11]),end=end,te=round(te),near=near and round(near,1),noroute=nr,fut=fut,done=done,blocked=collections.Counter(blocked).most_common(3),wat=wat,next=round(tn),nx=nxt[1][-90:],mins=round((tn-t0)/1200,2),stuck=round(st,2)))
json.dump(out,open(sys.argv[2],'w'))
for o in out: print(o['batch'],o['seed'],o['who'],o['t0'],'#%d'%o['num'],'start',o['start'],'at',o['at'],'dy',o['at'] and o['start'][1]-o['at'][1],'|',o['end'],round((o['te']-o['t0'])/20),'s near',o['near'],'| noroute',[(a,c) for a,c,_ in o['noroute']][:4],'fut',o['fut'],'done',o['done'],'wat',o['wat'],o['blocked'][:1],'| next',o['mins'],'stuck',o['stuck'],o['nx'][:0])
