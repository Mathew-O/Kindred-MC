# For the 15: how shut in the player was where it died (its kept box): of the 7x5x7 cells round the death spot (feet -1
# to +3), how many are air, and whether open air reaches past 3 blocks on a straight line out (a cave or the sky, not a
# 1x2 dig). And the first foe from its console's "fight starts with" line in the trouble.
import json,re,math,glob,collections
REP={'e40c18':'../run18/{s}','e40c19':'../z19/a{s}/{s}','e40c20':'../e20/e40-seed-{s}-1/{s}'}
RUN={'e40c18':'../run18','e40c19':'../run19','e40c20':'../e20'}
for r in json.load(open('split.json')):
    rp=REP[r['batch']].format(s=r['seed'])+f"/replays/world/{r['player']}-{r['tick']}"
    try: j=json.load(open(rp+'/replay.json')); sn=open(rp+'/replay.snbt').read()
    except FileNotFoundError: print(r['batch'],r['seed'],r['player'],r['way'],'no kept moment'); continue
    pal=[]; 
    m=re.search(r'palette: \[(.*?)\]\s*,?\s*\n?\s*(?:blocks|data)',sn,re.S)
    solid=set()
    for b in re.finditer(r'\{pos: \[(-?\d+), (-?\d+), (-?\d+)\], state: "([^"]+)"',sn):
        if not re.search(r'air|water|lava|grass|torch|snow|flower|vine',b[4]): solid.add((int(b[1]),int(b[2]),int(b[3])))
    at=[int(math.floor(v)) for v in j['at']]
    cells=[(at[0]+dx,at[1]+dy,at[2]+dz) for dx in range(-3,4) for dy in range(-1,4) for dz in range(-3,4)]
    air=sum(1 for c in cells if c not in solid)
    reach=0
    for dx,dz in ((1,0),(-1,0),(0,1),(0,-1),(1,1),(1,-1),(-1,1),(-1,-1)):
        k=0
        while k<8 and (at[0]+dx*(k+1),at[1],at[2]+dz*(k+1)) not in solid and (at[0]+dx*(k+1),at[1]+1,at[2]+dz*(k+1)) not in solid: k+=1
        reach=max(reach,k)
    sky=all((at[0],at[1]+h,at[2]) not in solid for h in range(1,8))
    c=(glob.glob(f"{RUN[r['batch']]}/{r['seed']}/console.txt")+glob.glob(f"{RUN[r['batch']]}/*{r['seed']}*/{r['seed']}/console.txt"))[0]
    st=r['tick']-r['trouble']; last=0; foe=None
    for l in open(c,errors='replace'):
        t=re.search(r"\(tick (\d+)\)|at tick (\d+)",l)
        if t and f"{r['player']} " in l: last=int(t[1] or t[2])
        if last>r['tick']: break
        if st-100<=last and foe is None and f"]: {r['player']} fight starts with" in l:
            f=re.search(r'fight starts with (\w+):.*?light (\d+) at Y (-?\d+)',l); foe=f.groups() if f else None
    print(r['batch'],r['seed'],r['player'],r['way'],'y',at[1],'air',air,'of',len(cells),'open line',reach,'sky',sky,'foe',foe)
