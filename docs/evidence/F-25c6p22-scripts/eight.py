# The lead's read of e40c18's eight piglin deaths (run 52176815722): for each, from its last crossing into the Nether to its
# death, the lines that answer: who began it, gold, crossbow or sword, the hold, the way back, F-25c6p20's line (E-07e5).
import re,sys,json
S='./'  # where e40c18's game artifacts are unpacked (see the page)
D=[("202","Echo",228697),("202","Echo",276306),("202","Kindred",273796),("20261030","Kindred",176632),("8675309","Echo",75525),
   ("8675309","Kindred",260534),("8675309","Echo",277334),("707","Echo",155337)]
TICK=re.compile(r"(\w+) (?:asked again|thinking) at tick (\d+)")
out=[]
for seed,nm,T in D:
    L=open(f"{S}e40-seed-{seed}-1/{seed}/console.txt",errors='replace').read().split('\n')
    t=None; tk=[]
    for l in L:
        m=TICK.search(l)
        if m and m[1]==nm: t=int(m[2])
        tk.append(t)
    di=next(i for i,l in enumerate(L) if f"]: {nm} died at" in l and f"(tick {T}," in l)
    li=max(i for i in range(di) if f"]: {nm} steps through the portal from overworld" in L[i])
    W=[(tk[i],L[i].split('INFO]: ',1)[-1]) for i in range(li,di+1) if re.search(rf"\b{nm}\b",L[i])]
    def first(pat,after=None):
        return next(((t,l) for t,l in W if re.search(pat,l) and (after is None or (t or 0)>=after)),(None,None))
    def last(pat,before=None):
        r=[(t,l) for t,l in W if re.search(pat,l) and (before is None or (t or 0)<=before)]
        return r[-1] if r else (None,None)
    land=tk[li]
    blow=last(r"F-25c6p5: first piglin blow")
    # the last trouble: the last first-blow's spell; its hold line the last before it
    hold=last(r"F-25c6p1: its step on stopped|held from the (blazes|fortress)|held from", blow[0])
    fstart=last(r"F-25c6p5: piglin fight starts", blow[0])
    pf=last(r"fight starts with piglin", blow[0])
    goldstep=[l for t,l in W if 'F-25c6p4' in l]
    goldline=goldstep[-1] if goldstep else ''
    nug=re.search(r"(\d+) nuggets' worth in hand",goldline)
    gold_seen=[l for t,l in W if re.search(r"gold_ore|nether_gold|gilded|gold block",l)]
    chest=[l for t,l in W if re.search(r"chest",l,re.I) and re.search(r"open|loot|take",l,re.I)]
    mined_gold=[l for t,l in W if 'native_break' in l and 'gold' in l]
    struck_first = pf[0] is not None and (blow[0] is None or pf[0] <= blow[0])
    e07=[l for t,l in W if 'E-07e5' in l and re.search(r"with ([2-9]|\d\d) mobs",l)]
    e07a=[l for t,l in W if 'E-07e5' in l]
    seen=re.findall(r"seen within 8 (\d+), within 16 (\d+), at all (\d+); remembered unseen (\d+)",(fstart[1] or '')+' '+(blow[1] or ''))
    way=re.findall(r"way back ([^;\]]*)",blow[1] or '')
    holdoff=re.search(r"seen ([\d.]+) off",hold[1] or '')
    out.append(dict(seed=seed,name=nm,tick=T,land=land,mins_in=round((T-land)/1200,1) if land else None,
        hold_t=hold[0],hold_to_blow=(blow[0]-hold[0]) if hold[0] and blow[0] else None,hold_off=holdoff[1] if holdoff else None,
        player_fought_first=struck_first,first_fight_t=pf[0],first_blow_t=blow[0],seen=seen,way=way,
        goldstep=goldline[:200],nuggets=nug[1] if nug else None,gold_seen=len(gold_seen),chests=len(chest),mined_gold=len(mined_gold),
        e07_two_plus=len(e07),e07_any=len(e07a),death=next(l for t,l in W if ' died at ' in l)[:160]))
for o in out: print(json.dumps(o)[:1400]); print()
json.dump(out,open('eight.json','w'),indent=1)
