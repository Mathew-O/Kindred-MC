import re,glob,math,statistics,collections
S="/tmp/claude-0/s/557730441331/scratchpad"
rows=[];spread=[]
for b,root in [("t72",S+"/p10/t72"),("t73",S+"/p10/t73"),("t74",S+"/t74")]:
    for con in sorted(glob.glob(root+"/e40-seed-*/*/console.txt")):
        seed=con.split("/")[-2]; L=open(con,errors="replace").read().splitlines()
        for p in ("Kindred","Sol","Echo"):
            work=None; died=None; dim_dead=None; wakes=[]
            for l in L:
                m=re.search(rf"\]: {p} goal at (-?\d+) (-?\d+) (-?\d+): (.*)",l)
                if m: work=(int(m[1]),int(m[2]),int(m[3]))
                m=re.search(rf"\]: {p} died at (-?\d+), (-?\d+), (-?\d+): ",l)
                if m: died=(int(m[1]),int(m[2]),int(m[3])); lastwork=work
                m=re.search(rf"\]: {p} respawned at (-?\d+), (-?\d+), (-?\d+)",l)
                if m and died:
                    w=(int(m[1]),int(m[2]),int(m[3])); wakes.append(w)
                    rows.append(dict(b=b,s=seed,p=p,wake=w,from_death=math.dist(w,died),from_work=math.dist(w,lastwork) if lastwork else None))
            if len(wakes)>=2:
                d=[math.dist(a,c) for i,a in enumerate(wakes) for c in wakes[i+1:]]
                distinct=len({(round(x/16),round(z/16)) for x,y,z in wakes})
                spread.append((b,seed,p,len(wakes),max(d),statistics.median(d),distinct))
print("respawns",len(rows))
fd=[r["from_death"] for r in rows]; fw=[r["from_work"] for r in rows if r["from_work"] is not None]
print("from the death: median %.0f, quartiles %s"%(statistics.median(fd),[round(x) for x in statistics.quantiles(fd,n=4)]))
print("from where it last worked: median %.0f, quartiles %s"%(statistics.median(fw),[round(x) for x in statistics.quantiles(fw,n=4)]))
print("players with 2+ wakings:",len(spread))
same=sum(1 for x in spread if x[4]<=16); print("all wakings within 16 of each other:",same,"; within 64:",sum(1 for x in spread if x[4]<=64))
print("max spread median %.0f, quartiles %s"%(statistics.median([x[4] for x in spread]),[round(v) for v in statistics.quantiles([x[4] for x in spread],n=4)]))
print("distinct 16-cells a player woke in: ",collections.Counter(x[6] for x in spread).most_common())
by=collections.defaultdict(list)
for r in rows: by[(r["b"],r["s"])].append(r["wake"])
g=[max(math.dist(a,c) for i,a in enumerate(w) for c in w[i+1:]) for w in by.values() if len(w)>1]
print("games",len(g),"max spread of all three players' wakings: median %.0f, max %.0f"%(statistics.median(g),max(g)))
beds=0
for con in glob.glob(S+"/p10/t7[23]/*/*/console.txt")+glob.glob(S+"/t74/*/*/console.txt"):
    beds+=len(re.findall(r"(?i)sleeps in|bed placed|set its spawn|spawn point set",open(con,errors="replace").read()))
print("bed/spawn lines in all consoles:",beds)
