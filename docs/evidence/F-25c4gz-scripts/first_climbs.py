import re, sys
base=sys.argv[1]
holds=[("101","Kindred"),("101","Sol"),("20261030","Kindred"),("303","Kindred"),("31102026","Kindred"),("31102026","Sol"),("31102026","Echo"),
       ("404","Kindred"),("404","Sol"),("404","Echo"),("505","Echo"),("606","Kindred"),("606","Sol"),("707","Kindred"),("707","Echo"),("8675309","Sol")]
IRON=re.compile(r"toward iron|for iron|Mine iron|Branch mine|Dig down toward iron")
tally=dict(trees=0, logs_before=0)
for seed,name in holds:
    L=open(f"{base}/e40-seed-{seed}-1/{seed}/console.txt",errors='replace').read().split('\n')
    w=[i for i,l in enumerate(L) if f"F-25c4gt: {name} would have crossed" in l][-1]
    resp=max(i for i,l in enumerate(L) if f"]: {name} respawned at" in l and i<w)
    nxt=min([i for i,l in enumerate(L) if f"]: {name} died at" in l and i>w],default=len(L))
    def tick(i):
        for j in range(i,min(len(L),i+3000)):
            m=re.search(r"tick (\d+)",L[j]) if name in L[j] else None
            if m: return int(m[1])
        return None
    iron=next((i for i in range(resp,nxt) if f"]: {name} goal at" in L[i] and IRON.search(L[i])),None)
    climb=next((i for i in range(resp,nxt) if f"]: {name} goal at" in L[i] and "Climb toward the surface for logs" in L[i]),None)
    end=iron if iron is not None else nxt
    logs=sum(int(m[1]) for i in range(resp,end) for m in [re.search(rf"\]: {name} picked up (\d+) minecraft:\w+_log",L[i])] if m)
    trees=sum(1 for i in range(resp,end) if (f"<{name}> " in L[i] and re.search(r"[Tt]rees here",L[i])) or (f"]: {name} goal at" in L[i] and ("Walk toward the trees seen" in L[i] or "Mine logs" in L[i])))
    nights=sum(1 for i in range(resp,end) if f"]: {name} goal at" in L[i] and "Dig in for the night" in L[i])
    why=purpose=None; cy=None
    if climb is not None:
        m=re.search(r"(?:Prepare|Fortress|Blaze rods): (.*?) - Climb",L[climb]); why=m[1] if m else None
        m=re.search(r"goal at -?\d+ (-?\d+) -?\d+",L[climb]); cy=m[1] if m else None
        for i in range(climb,min(nxt,climb+600)):
            if f"F-25c6k3j: {name} Prepare makings → GATHER_LOGS" in L[i]:
                m=re.search(r"\((Gather logs[^)]*)\) for (\S+?):",L[i]); purpose=f"{m[1]} for {m[2]}" if m else None; break
    rm=re.search(r"respawned at (-?\d+), (-?\d+), (-?\d+)",L[resp])
    iy=re.search(r"goal at -?\d+ (-?\d+) -?\d+",L[iron])[1] if iron is not None else None
    steps_before=sum(1 for i in range(resp,end) if f"]: {name} goal at" in L[i])
    tally['trees']+= (logs>0 or trees>0); tally['logs_before']+=logs>0
    print(f"{seed} {name}: woke y {rm[2]}; to iron: {'yes, at y '+iy if iron is not None else 'never'}; before it: logs {logs}, tree steps/sightings {trees}, nights {nights}; first climb for logs at y {cy}: [{why}] {purpose or ''}")
print(tally)
