# F-25c6p23, the price: the crossings with no iron pickaxe and four or more gold known or held (F-25c6p8's "crosses for
# gold with fewer than four ingots: I ingots' worth, S gold ore seen; no iron pickaxe", I + S >= 4), in e40c18 and e40c19.
# For each: the trip's end (back through, or its death, and by what); iron held (the last "Mine iron ore (have/wanted)" since
# its last death, else none) and iron ore it knew (every "... iron ore at X, Y, Z" it named, less those it broke, by the
# crossing) within 64 of its way since its last death or of the portal; gold as the line has it (S is its whole knowledge,
# no places are logged); how long it had been at Prepare (its first Prepare goal since its last death, to the crossing); and
# what an iron pickaxe and golden boots took elsewhere in the same games (the median of F-25c6p8's "gold on its way done after
# N ticks ... a golden piece made", and of the span from a spell's first "Mine iron ore" goal to "Craft iron pickaxe" done).
# Run: python3 p23.py <run> [<run> ...], each <run>/<seed>/console.txt.
import re,sys,glob,math,statistics,collections
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
CROSS=re.compile(r"\]: (\w+) F-25c6p8: crosses for gold with fewer than four ingots: (\d+) ingots' worth, (\d+) gold ore seen; no iron pickaxe")
BACK=re.compile(r"\]: (\w+) steps through the portal from the_nether")
GOAL=re.compile(r"\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)")
IRONAT=re.compile(r"\]: (\w+) .*iron ore at (-?\d+), (-?\d+), (-?\d+)")
IRONBROKE=re.compile(r"\]: (\w+) memory forgotten: IRON_ORE at (-?\d+), (-?\d+), (-?\d+), its own break")
HAVE=re.compile(r"Mine iron ore \((\d+)/(\d+)\)")
GOLDDONE=re.compile(r"\]: (\w+) F-25c6p8: gold on its way done after (\d+) ticks: .*a golden piece made")
PICK=re.compile(r"\]: (\w+) native_craft COMPLETED \[Craft iron pickaxe\]")
rows=[]; goldtimes=[]; picktimes=[]
for run in sys.argv[1:]:
    for c in sorted(glob.glob(f"{run}/*/console.txt")):
        seed=c.split('/')[-2]; last={}; died={}; path=collections.defaultdict(list); known=collections.defaultdict(dict); have={}; prep={}; trip={}; ironstart={}
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m: last[m[1] or m[3]]=int(m[2] or m[4])
            m=DIED.search(l)
            if m:
                p,t=m[1],int(m[2]); last[p]=t
                if p in trip: r=trip.pop(p); r['end']='died'; r['cause']=l.split(': ',2)[-1][:90]; r['endtick']=t
                died[p]=t; path[p]=[]; have.pop(p,None); prep.pop(p,None); ironstart.pop(p,None); continue
            m=BACK.search(l)
            if m and m[1] in trip: r=trip.pop(m[1]); r['end']='back'; r['endtick']=last.get(m[1],0); continue
            m=GOAL.search(l)
            if m:
                p=m[1]; pos=(int(m[2]),int(m[3]),int(m[4])); g=m[5]
                if p not in trip: path[p].append(pos)
                h=HAVE.search(g)
                if h: have[p]=(int(h[1]),last.get(p,0)); ironstart.setdefault(p,last.get(p,0))
                if 'Prepare:' in g: prep.setdefault(p,last.get(p,0))
            m=IRONAT.search(l)
            if m: known[m[1]][(int(m[2]),int(m[3]),int(m[4]))]=True
            m=IRONBROKE.search(l)
            if m: known[m[1]].pop((int(m[2]),int(m[3]),int(m[4])),None)
            m=GOLDDONE.search(l)
            if m: goldtimes.append(int(m[2]))
            m=PICK.search(l)
            if m and m[1] in ironstart: picktimes.append(last.get(m[1],0)-ironstart.pop(m[1]))
            m=CROSS.search(l)
            if m:
                p=m[1]; ing,seen=int(m[2]),int(m[3])
                if ing+seen<4: continue
                way=path[p] or []; here=way[-1] if way else None; t=last.get(p,0)
                pts=way+([here] if here else [])
                kin=[k for k in known[p] if pts and min(math.dist(k,q) for q in pts[-400:])<=64]
                r=dict(run=run.rstrip('/').split('/')[-1],seed=seed,player=p,tick=t,ingots=ing,seen=seen,iron_held=have[p][0] if p in have and t-have[p][1]<=6000 else 0,iron_known=len(kin),
                       prepare=t-prep[p] if p in prep else None,since_death=t-died.get(p,0),end=None,cause='')
                rows.append(r); trip[p]=r
        for p,r in trip.items(): r['end']='game end'
print('crossings',len(rows),'dead',sum(r['end']=='died' for r in rows),'by a piglin',sum('Piglin' in r['cause'] for r in rows))
ok=lambda r:r['iron_held']+r['iron_known']>=3
pig=lambda r:'by Piglin' in r['cause']
print('three iron held or known within 64:',sum(ok(r) for r in rows),'of them dead',sum(ok(r) and r['end']=='died' for r in rows),'by a piglin (not a brute)',sum(ok(r) and pig(r) for r in rows),'of',sum(pig(r) for r in rows))
print('gold: four or more known or held in all',len(rows),'(by the selection); the least seen',min(r['seen'] for r in rows),'; no places logged')
print('gold boots elsewhere (a golden piece made), ticks: n',len(goldtimes),'median',statistics.median(goldtimes) if goldtimes else None,sorted(goldtimes))
print('iron pickaxe elsewhere (first Mine iron ore goal of the spell to the craft), ticks: n',len(picktimes),'median',statistics.median(picktimes) if picktimes else None)
pp=[r['prepare'] for r in rows if r['prepare'] is not None]; print('at Prepare before crossing: n',len(pp),'median',statistics.median(pp) if pp else None)
for r in rows: print(r)
