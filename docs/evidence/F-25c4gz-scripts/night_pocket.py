# F-25c4hf: climbs for logs that begin right after a night step, in later lives (arm B, e40c16, run 52070287297).
# A climb: a run of the player's goal lines that say "Climb toward the surface for logs", unbroken by any other goal line.
# It "begins right after a night's shelter" when the player's goal line just before it holds "for the night",
# "before daylight", "Wait for daylight" or "Seal the shelter". It ends at the first goal line that is no climb (or the
# life's end). Ticks: the last "asked again at tick N" or "thinking at tick N" at or before each line (see split.py on the
# clock). Minutes: ticks / 1,200.
import re, sys, glob
base=sys.argv[1]
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
NIGHT=re.compile(r"for the night|before daylight|Wait for daylight|Seal the shelter")
CLIMB="Climb toward the surface for logs"
rows=[]
for f in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
    seed=f.split('/')[-2]; L=open(f,errors='replace').read().split('\n')
    tk=[None]*len(L); last=None
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m and len(m[1])<9: last=int(m[1])
        tk[i]=last
    nxt=None
    for i in range(len(L)-1,-1,-1):
        if tk[i] is None: tk[i]=nxt
        else: nxt=tk[i]
    names=sorted(set(m[1] for l in L for m in [re.search(r"\]: (\w+) respawned at",l)] if m))
    for name in names:
        resp=[i for i,l in enumerate(L) if f"]: {name} respawned at" in l]
        deaths=[i for i,l in enumerate(L) if f"]: {name} died at" in l]
        goals=[i for i,l in enumerate(L) if f"]: {name} goal at" in l]
        for r in resp:
            end=min([d for d in deaths if d>r],default=len(L)-1)
            g=[i for i in goals if r<i<end]
            k=0
            while k<len(g):
                if CLIMB in L[g[k]] and k>0 and NIGHT.search(L[g[k-1]]):
                    a=k
                    while k<len(g) and CLIMB in L[g[k]]: k+=1
                    stop=g[k] if k<len(g) else end
                    y=lambda i: re.search(r"goal at -?\d+ (-?\d+) -?\d+",L[i])[1]
                    ya=y(g[a]); yb=y(g[k-1])
                    t0,t1=tk[g[a]],tk[stop]
                    if t0 is not None and t1 is not None: rows.append((seed,name,t0,t1,ya,yb,(t1-t0)/1200))
                    continue
                k+=1
print("game\tplayer\tstart tick\tend tick\tstart y\tlast climb y\tminutes")
for x in rows: print("\t".join(map(str,x[:6]))+f"\t{x[6]:.1f}")
print(f"# {len(rows)} climbs, {sum(x[6] for x in rows):.0f} minutes")
