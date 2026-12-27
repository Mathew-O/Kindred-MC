# F-25c6p3 look (the lead, 2026-12-27): the piglin deaths of a batch, and which of two rows' conditions held in each.
# Run: python3 -I piglin_reach.py <label> <folder of e40-seed-*-1> ...
# A piglin death: a "<name> died at" line whose cause names Piglin (not Zombified Piglin). Its engagement: the player's
# first "fight starts with piglin" line of its last run of them (no gap over 600 ticks; the last within 1,200 ticks of the
# death): health and armour then, and its first
# "fight back - ... piglin" goal step from there (its first answer). The clock: "asked again/thinking at tick N".
# F-25c6p3 (parked, the lead's rule of 2026-12-23): in the Nether, a piglin (not a brute), its first answer "Fight piglin",
#   with no armour or under 12 health at the start. Gold worn and whether the way it came was open are not in the console:
#   told, not read.
# F-25c6p11 (as it stands, reach.py's condition): shot by a piglin, a shield held, doing a back-off or a cover.
import re, sys, glob
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
rows=[]
args=sys.argv[1:]
for k in range(0,len(args),2):
    label,base=args[k],args[k+1]
    for f in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
        seed=f.split('/')[-2]; L=open(f,errors='replace').read().split('\n')
        tk=[None]*len(L); last=None
        for i,l in enumerate(L):
            m=TICK.search(l)
            if m: last=int(m[1])
            tk[i]=last
        for i,l in enumerate(L):
            m=re.search(r"\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): \w+ (?:was )?(.*?) \(tick (\d+), (.*)$",l)
            if not m or "Piglin" not in m[5] or "Zombified" in m[5]: continue
            name,cause,tick,rest=m[1],m[5],int(m[6]),m[7]
            arm=re.search(r"armour (\d+)",rest); shield="a shield" in rest
            doing=re.search(r'doing "([^"]*)" in "([^"]*)"',rest)
            # its engagement's start: the first of its last run of "fight starts with piglin" lines, no gap over 600 ticks, the
            # last within 1,200 ticks of the death
            start=None; edge=tick
            for j in range(i-1,-1,-1):
                if tk[j] is not None and edge-tk[j]>(1200 if start is None else 600): break
                if f"]: {name} fight starts with piglin" in L[j]:
                    start=j; edge=tk[j] if tk[j] is not None else edge
            h=a=None; first=None; nether=None
            if start is not None:
                mh=re.search(r"health ([\d.]+).*armour (\d+)",L[start]); h=float(mh[1]); a=int(mh[2])
                for j in range(start,i):
                    g=re.search(rf"\]: {name} goal at .*fight back - ((?:Fight|Back off from|Take cover from)[^:(]*piglin[^:(]*)",L[j])
                    if g: first=g[1].strip(); break
            # the world: the last goal line's dimension is not logged; the death's own "Nether" in the doing, or y and the step
            where=doing[2] if doing else ""
            nether=not where.startswith("Overworld")
            brute="Brute" in cause
            p3 = (not brute) and nether and first is not None and first.startswith("Fight piglin") and h is not None and (a==0 or h<12)
            p11 = cause.startswith("shot by") and shield and bool(doing) and re.search(r"[Bb]ack off|[Tt]ake cover", doing[1]+" "+doing[2]) is not None
            rows.append(dict(b=label,seed=seed,name=name,tick=tick,cause=cause.split(" by")[0],brute=brute,h=h,a=a,first=first,
                             shield=shield,doing=(doing[1] if doing else ""),p3=p3,p11=p11))
print("batch | seed | player | tick | cause | health, armour at the start | first answer | shield | doing at death | F-25c6p3 | F-25c6p11")
for r in rows:
    print(f"{r['b']} | {r['seed']} | {r['name']} | {r['tick']} | {r['cause']}{' (brute)' if r['brute'] else ''} | "
          f"{'—' if r['h'] is None else f'{r[chr(104)]:.1f}, {r[chr(97)]}'} | {r['first'] or '—'} | {'yes' if r['shield'] else 'no'} | {r['doing']} | "
          f"{'yes' if r['p3'] else ''} | {'yes' if r['p11'] else ''}")
import collections
for b in dict.fromkeys(r['b'] for r in rows):
    R=[r for r in rows if r['b']==b]
    print(f"# {b}: {len(R)} piglin deaths; F-25c6p3 {sum(r['p3'] for r in R)}; F-25c6p11 {sum(r['p11'] for r in R)}; both {sum(r['p3'] and r['p11'] for r in R)}; neither {sum(not r['p3'] and not r['p11'] for r in R)}")
