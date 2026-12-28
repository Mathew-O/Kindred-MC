import re,json
S='./'  # as eight.py
E=json.load(open('eight.json'))
TICK=re.compile(r"(\w+) (?:asked again|thinking) at tick (\d+)")
for e in E:
    seed,nm,T=e['seed'],e['name'],e['tick']
    L=open(f"{S}e40-seed-{seed}-1/{seed}/console.txt",errors='replace').read().split('\n')
    t=None; rows=[]
    for l in L:
        m=TICK.search(l)
        if m and m[1]==nm: t=int(m[2])
        if t is None: continue
        a=(e['hold_t'] or T-1500)-200; b=(e['first_blow_t'] or T)+40
        if a<=t<=b and re.search(rf"\]: {nm} (goal at|F-25c6p|gold first|held from|native_\w+ (BLOCKED|CANCELLED)|fight starts|steps through)",l):
            rows.append((t,re.sub(r'^.*INFO\]: ','',l)))
    print('==',seed,nm,T,'hold',e['hold_t'],'blow',e['first_blow_t'])
    seen=set()
    for t,l in rows:
        k=re.sub(r'[\d.-]+','N',l)[:70]
        if k in seen: continue
        seen.add(k); print(' ',t,l[:200])
