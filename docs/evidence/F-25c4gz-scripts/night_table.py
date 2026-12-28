# F-25c4gz, NIGHT (the lead's question): of the climbs for a table's logs (the chestplate's or the shield's, as split.py names
# them), after a later life's first step toward iron, the minutes that follow a night it dug in within 8 blocks of its own
# table, set down in that life and not taken up again since. Run: python3 -I night_table.py <folder of e40-seed-*-1>.
# Its table: the goal line's place before "native_place COMPLETED [Place a crafting table]"; taken up: "native_break COMPLETED
# [Pick up the crafting table]" or "native_goto COMPLETED [Pick up crafting table]". The night: a goal line "Dig in for the
# night" (its place). The clock as split.py's.
# F-25c4gz: the climb minutes after a later life's first step toward iron, split by what the logs were for
# (the F-25c6k3j makings line), by F-25c4gy's cover, by how each climb ended, and the two tables' climbs by the step
# that came next. Run: python3 -I split.py <folder holding the e40-seed-*-1 artifacts>.
# The clock: only "asked again at tick N" and "thinking at tick N", which always move on. Other lines name a tick to
# come (a deadline, "until tick N"); read as the clock, they sent it back, and the line-by-line sums counted the jumps
# as time (906 minutes in all where it is 741, and 120 night-pocket minutes where it is 19).
import re, sys, glob, collections
base=sys.argv[1]
IRON=re.compile(r"toward iron|for iron|Mine iron|Branch mine|Dig down toward iron")
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
LOGAT=re.compile(r"(?:Mine logs|Walk to logs|Clear the way to logs|trees seen|trees \w+ found) at (-?\d+), (-?\d+), (-?\d+)")
CLIMB="Climb toward the surface for logs"
NIGHT=re.compile(r"for the night|before daylight|Wait for daylight|Seal the shelter")
def purpose(what, forwhat, why):
    if what is None:
        w=why or ""
        if "fuel" in w: return "fuel"
        if re.search(r"weapon|[Ss]word", w): return "weapon"
        if "shield" in w: return "shield (no makings line)"
        if "chestplate" in w: return "chestplate (no makings line)"
        if "pickaxe" in w: return "pickaxe (no makings line)"
        return "other: "+w[:40]
    if forwhat=="stone_sword": return "weapon"
    if forwhat=="shield":
        if what=="planks": return "shield's planks"
        if what=="a crafting table": return "shield's table"
        return "pickaxe for the shield's iron"
    if forwhat=="iron_chestplate":
        if what=="a crafting table": return "chestplate's table"
        if what=="sticks": return "sticks for the chestplate's pickaxe"
        return "chestplate: "+what
    if forwhat=="stone_pickaxe": return "a spare pickaxe's table/sticks"
    return f"{what} for {forwhat}"
GY={"shield's planks","shield's table","fuel"}
tot=collections.Counter(); bygy=collections.Counter(); byend=collections.Counter(); bypurp=collections.Counter(); night_min=0; all_min=0
cross=collections.Counter(); ENDS=collections.Counter(); TOT=collections.Counter(); NB=collections.Counter(); NBL=[]
for f in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
    L=open(f,errors='replace').read().split('\n')
    tk=[None]*len(L); last=None
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m and len(m[1])<9: last=int(m[1])
        tk[i]=last
    nxtv=None
    for i in range(len(L)-1,-1,-1):
        if tk[i] is None: tk[i]=nxtv
        else: nxtv=tk[i]
    names=sorted(set(m[1] for l in L for m in [re.search(r"\]: (\w+) respawned at",l)] if m))
    for name in names:
        resp=[i for i,l in enumerate(L) if f"]: {name} respawned at" in l]
        deaths=[i for i,l in enumerate(L) if f"]: {name} died at" in l]
        goals=[i for i,l in enumerate(L) if f"]: {name} goal at" in l]
        for r in resp:
            end=min([d for d in deaths if d>r],default=len(L)-1)
            g=[i for i in goals if r<i<end]
            iron=next((i for i in g if IRON.search(L[i])),None)
            # known logs before the first step toward iron, and its place then
            gyok="no tree known"; night=False
            if iron is not None:
                m=re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)",L[iron]); px,pz=int(m[1]),int(m[3])
                ds=[((int(a[1])-px)**2+(int(a[3])-pz)**2)**.5 for i in range(r,iron) if name in L[i] for a in [LOGAT.search(L[i])] if a]
                if ds: gyok="tree within 24" if min(ds)<=24 else "tree known farther"
                night=any(NIGHT.search(L[i]) for i in g if i<=iron and tk[i] is not None and tk[iron] is not None and tk[iron]-tk[i]<=600)
            # climb segments
            seg=None
            segs=[]
            for k,(a,b) in enumerate(zip(g,g[1:]+[end])):
                dt=max(0,(tk[b] or 0)-(tk[a] or 0)) if tk[a] is not None and tk[b] is not None else 0
                if CLIMB in L[a]:
                    if seg is None: seg={"start":a,"min":0,"stop":b}
                    seg["min"]+=dt/1200; seg["stop"]=b
                else:
                    if seg: segs.append(seg); seg=None
            if seg: segs.append(seg)
            for s in segs:
                a=s["start"]
                # night pocket: the goal before the climb's start is a night one
                prev=[i for i in g if i<a]
                if prev and NIGHT.search(L[prev[-1]]): night_min+=s["min"]
                if iron is None or a<iron: continue
                all_min+=s["min"]
                m=re.search(r"goal at -?\d+ -?\d+ -?\d+: (.*?) - Climb",L[a]); why=m[1] if m else None
                what=forwhat=None
                for i in range(a,min(len(L),s["stop"]+1)):
                    if f"F-25c6k3j: {name} Prepare makings" in L[i]:
                        mm=re.search(r"\(Gather logs for ([^)]*)\) for (\S+?):",L[i])
                        if mm: what,forwhat=mm[1],mm[2]
                        break
                p=purpose(what,forwhat,why)
                nxt=min([t["start"] for t in segs if t["start"]>a]+[end])
                logs=next((i for i in range(a,nxt) if re.search(rf"\]: {name} picked up \d+ minecraft:\w+_log",L[i])),None)
                e="logs in hand" if logs is not None else ("died" if nxt==end and end in deaths else "given up (another step, or the game's end)")
                cov = "gy would have" if (p in GY and gyok=="tree within 24" and not night) else ("gy's purpose, but "+("by night" if (p in GY and gyok=='tree within 24') else gyok) if p in GY else "not gy's (other wood)")
                bypurp[p]+=s["min"]
                if p in ("chestplate's table","shield's table"):
                    TOT[p]+=s["min"]
                    # its table down then, and the night before the climb beside it
                    tbl=None; nightBeside=False
                    for i in range(r,a):
                        l=L[i]
                        if f"]: {name} native_place COMPLETED [Place a crafting table]" in l:
                            g0=[k for k in g if k<i]
                            if g0:
                                m3=re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)",L[g0[-1]]); tbl=(int(m3[1]),int(m3[2]),int(m3[3])); nightBeside=False
                        elif f"]: {name} native_break COMPLETED [Pick up the crafting table]" in l or f"]: {name} native_goto COMPLETED [Pick up crafting table]" in l:
                            tbl=None; nightBeside=False
                        elif tbl and f"]: {name} goal at" in l and "Dig in for the night" in l:
                            m3=re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)",l)
                            if sum((int(m3[k+1])-tbl[k])**2 for k in range(3))<=64: nightBeside=True
                    if nightBeside:
                        NB[p]+=s["min"]; NBL.append((f.split('/')[-2],name,tk[a],round(s["min"],1)))
print("table climbs, minutes:", dict((k,round(v)) for k,v in TOT.items()))
print("of them after a night dug in beside its own table, left there:", dict((k,round(v,1)) for k,v in NB.items()), "in all", round(sum(NB.values()),1))
for x in NBL: print("  ",*x)
