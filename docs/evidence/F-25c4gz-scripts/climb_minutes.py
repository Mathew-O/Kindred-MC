import re, sys, glob, statistics, bisect
base=sys.argv[1]
IRON=re.compile(r"toward iron|for iron|Mine iron|Branch mine|Dig down toward iron")
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
rows=[]
for f in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
    seed=f.split('/')[-2]; L=open(f,errors='replace').read().split('\n')
    # A tick for every line: the last "asked again at tick N" or "thinking at tick N" at or before it, else the next one.
    # Only those two: other lines name a tick to come (a deadline, "until tick N"), and read as the clock they sent it
    # back, which the sums below counted as time (906 minutes in all where it is 741).
    tk=[None]*len(L); last=None
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m and len(m[1])<9: last=int(m[1])
        tk[i]=last
    nxtv=None
    for i in range(len(L)-1,-1,-1):
        if tk[i] is None: tk[i]=nxtv
        else: nxtv=tk[i] if nxtv is None else nxtv
    names=sorted(set(m[1] for l in L for m in [re.search(r"\]: (\w+) respawned at",l)] if m))
    for name in names:
        resp=[i for i,l in enumerate(L) if f"]: {name} respawned at" in l]
        deaths=[i for i,l in enumerate(L) if f"]: {name} died at" in l]
        goals=[i for i,l in enumerate(L) if f"]: {name} goal at" in l]
        for r in resp:
            end=min([d for d in deaths if d>r],default=len(L)-1)
            g=[i for i in goals if r<i<end]
            iron=next((i for i in g if IRON.search(L[i])),None)
            climb=0
            for a,b in zip(g,g[1:]+[end]):
                if tk[a] is None or tk[b] is None: continue
                dt=max(0,tk[b]-tk[a])
                if iron is not None and a>=iron and "Climb toward the surface for logs" in L[a]: climb+=dt
            life=(tk[end]-tk[r]) if tk[end] is not None and tk[r] is not None else 0
            rows.append((seed,name,climb/1200,life/1200,iron is not None))
n=len(rows); s=sum(x[2] for x in rows)
print(f"later lives {n}, {sum(1 for x in rows if x[4])} with a step toward iron; minutes on 'Climb toward the surface for logs' after the first step toward iron: total {s:.0f}, mean a later life {s/n:.1f}, median {statistics.median([x[2] for x in rows]):.1f}; later lives' game minutes {sum(x[3] for x in rows):.0f}")
for x in sorted(rows,key=lambda x:-x[2])[:6]: print(f"  {x[0]} {x[1]}: {x[2]:.0f} of {x[3]:.0f}")
