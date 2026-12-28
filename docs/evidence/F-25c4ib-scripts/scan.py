"""F-25c4ib: stays within 8 blocks of where they began with 10 or more stuck minutes (four columns). scan.py GAMES BATCH SEED OUT, GAMES holding BATCH/SEED/console.txt; needs tools/eval/shut_in_minutes.py (F-25c4hx)."""
import sys,json,math,re
sys.path.insert(0,'tools/eval')
import shut_in_minutes as I; U=I.U
from pathlib import Path
import collections
root,b,s,to=sys.argv[1:5]; f=Path(root)/b/s
r=json.loads((f/'eval-result.json').read_text()); total=r['ticksRun']; raw=list(U.C.M.lines(f)); k=U.C.M.clock(raw,total); lines=[(k(t),x) for t,x in raw]
loops=U.circle_spans(f,r['players']); missed=[x for x in U.C.M.read(f)[1] if x['missed']]; out=[]
for name,rec in r['players'].items():
    p=U.C.Player(f,name,rec,lines,total)
    mine=[(x['start'],x['end'],x['minutes']-x['counted']) for x in missed if x['player']==name]
    pc=p.pieces(); counted=[(a,z,min(1,m*1200/max(1,z-a))) for a,z,m in pc+mine]+loops[name]
    under={a:q for a,_,q in U.stays(p.goals,p.deaths,total)}; fourth=[]
    for a,m,_,_ in U.fourth(p.goals,p.deaths,total,counted):
        w=sum(y-x for x,y,_ in under[a]); fourth+=[(x,y,m*(y-x)/w) for x,y,_ in under[a]]
    pieces=pc+mine+[(a,z,(z-a)/1200) for a,z,_ in loops[name]]+fourth
    left=[t for t,x in p.lines if 'left the game' in x or 'leaves the player list' in x]
    g=p.goals; i=0; last=-1; best=[]
    # every start; keep the stays that hold most, no two overlapping
    deaths=sorted(p.deaths)+[math.inf]
    ends=[]; j=0
    cand=[]; seen=None
    for i in range(len(g)):
        if i and g[i][1]==g[i-1][1]: continue
        t0,at,_=g[i]; d=next(x for x in deaths if x>t0); q=i
        while q<len(g) and g[q][0]<d and math.dist(g[q][1],at)<=8: q+=1
        end=min(d,g[q][0] if q<len(g) else total)
        if end-t0<12000: continue
        m=sum(m*I.within(a,z,[(t0,end,0)]) for a,z,m in pieces)
        if m>=10: cand.append((m,t0,end,at,end==d,end>=total-1,i,q))
    cand.sort(key=lambda c:(-c[0],c[1])); keep=[]
    for c in cand:
        if all(c[2]<=o[1] or c[1]>=o[2] for o in keep): keep.append(c)
    for m,t0,end,at,died,toend,i,q in keep:
        w=collections.Counter()
        for x,n in zip(g[i:q],g[i+1:q]+[(end,0,'')]): w[re.sub(r'-?\d+','N',x[2])[:110]]+=min(n[0],end)-x[0]
        out.append(dict(batch=b,seed=s,who=name,m=round(m,1),t0=round(t0),end=round(end),at=at,died=died,toend=toend,pick=p.has_pick(t0+1),steps=[(round(v/1200,1),x) for x,v in w.most_common(7)],
          changes=q-i,left=[round(x) for x in left if t0-5<=x<=end+5],sum=round(sum(m for _,_,m in pieces),1)))
json.dump(out,open(f'{to}/{b}-{s}.json','w'))
