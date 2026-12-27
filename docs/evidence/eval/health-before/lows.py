# Lives whose last trouble began under 6 health: what took them from 14 or more to under 6 (FACTIONS A, the lead's read).
import sys,re,json,glob,os,collections
exec(open('food.py').read().split("if __name__=='__main__'")[0])
from tl import THREAT
ART={'c72':'/tmp/claude-0/s/557730441331/scratchpad/p10/t72','c73':'/tmp/claude-0/s/557730441331/scratchpad/p10/t73','c74':'/tmp/claude-0/s/557730441331/scratchpad/t74'}
def dim_of(b,s,p,ev):
    d=[l for t,l in ev if l.startswith(p+' died at')]
    m=re.search(r'\(tick (\d+)',d[-1]) if d else None
    if m:
        rp=f"{ART[b]}/e40-seed-{s}-1/{s}/replays/world/{p}-{m[1]}/replay.json"
        if os.path.exists(rp): return json.load(open(rp))['dimension'].split(':')[1], 'replay'
    return None,'none'
GROUP=lambda c: ('arrow' if 'arrow' in c else 'fire or lava' if c in('onFire','lava','inFire','hotFloor') or 'fireball' in c
    else 'fall' if c=='fall' else 'water' if c in('drown',) else 'hunger' if c=='starve' else 'in a wall' if c=='inWall'
    else 'potion or wither' if c in('magic','witch\'s potion','wither') else 'mob: '+c)
rows=[]
for (b,s,p,n),v in V.items():
    if not v['dead']: continue
    ev=v['ev']; T=v['t1']
    thr=[t for t,l in ev if THREAT.search(l) and T-6000<=t<=T]
    start=T
    if thr:
        k=len(thr)-1
        while k>0 and thr[k]-thr[k-1]<=300: k-=1
        start=thr[k]
    h=v['h']; told=[x for t,x in h if t<=start]
    hp0=told[-1] if told else None
    if hp0 is None or hp0>=6: continue
    # the last time it was 14 or more before the trouble began
    hi=[t for t,x in h if t<=start and x>=14]
    t_hi=hi[-1] if hi else v['t0']
    lost=collections.Counter(); seen=0.0
    for t,l in ev:
        if t_hi<t<=start and 'hurt fast' in l and l.startswith(p+' hurt fast'):
            m=re.search(r'hurt fast: ([\d.]+) in \d+ ticks, \d+ hit\(s\), by (.*?); health',l)
            if not m: continue
            for part in m[2].split(', '):
                q=re.match(r"(.*) ([\d.]+)$",part.strip())
                if q: lost[GROUP(q[1])]+=float(q[2]); seen+=float(q[2])
    under=[t for t,x in h if t<=T and x<6]
    first_under=next((t for t,x in h if t>t_hi and x<6),start)
    food=at(v['P'],start) if v['P'] else None
    step=[w for t,w in v['W'] if t<=start]
    dim,src=dim_of(b,s,p,ev)
    rows.append(dict(b=b,s=s,p=p,T=T,dim=dim,src=src,hp0=hp0,t_hi=t_hi,start=start,drop=14-hp0 if hi else None,
        lost=dict(lost),seen=seen,under=T-first_under,food=food,step=(step[-1] if step else '')[:70],fromhi=bool(hi)))
json.dump(rows,open('lows.json','w'),indent=0)
print('lives ending so',len(rows),collections.Counter((r['b'],r['dim']) for r in rows))
for dim in ('overworld','the_nether',None):
    R=[r for r in rows if r['dim']==dim]
    if not R: continue
    tot=collections.Counter(); lives=collections.Counter(); quarter=collections.Counter()
    for r in R:
        for c,x in r['lost'].items():
            tot[c]+=x; lives[c]+=1
            if r['drop'] and x>=r['drop']/4: quarter[c]+=1
    drop=sum(r['drop'] for r in R if r['drop']); seen=sum(r['seen'] for r in R)
    print(f"== {dim}: {len(R)} lives; from 14+ in {sum(r['fromhi'] for r in R)}; health lost from 14 to the trouble {drop:.0f}, told by 'hurt fast' {seen:.0f} ({100*seen/max(1,drop):.0f}%)")
    for c,x in tot.most_common(12): print(f"   {c:24s} {x:6.1f} ({100*x/max(1,drop):4.1f}% of the drop)  in {lives[c]} lives, a quarter or more of that life's drop in {quarter[c]}")
    import statistics
    un=[r['under'] for r in R]; print('   ticks under 6 before death: median',statistics.median(un),'quartiles',statistics.quantiles(un,n=4) if len(un)>3 else un)
    print('   food points as it began: median',statistics.median([r['food'] for r in R if r['food'] is not None]), 'zero',sum(1 for r in R if r['food']==0))
