"""F-25c6k45: who broke obsidian beside a portal known in the game. python3 frames.py RUN...: folders of seed folders with console.txt."""
import re,sys,collections
from pathlib import Path
P=r'(-?\d+), (-?\d+), (-?\d+)'
games=0; rows=[]; obs=0
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    f=d/'console.txt'
    if not f.exists(): continue
    games+=1; L=f.read_text(errors='replace').split('\n')
    por={}  # portal cell -> first line it is told of as lit
    for i,l in enumerate(L):
        if 'ortal' not in l and 'PORTAL' not in l: continue
        for m in re.finditer(r'(?:PORTAL at|portal at|portal \w+ (?:lit|told it of) at|goes through its portal at|walk to the portal,|into the portal at) '+P,l):
            por.setdefault(tuple(map(int,m.groups())),i)
    near=lambda c,i:[q for q,j in por.items() if j<i and abs(q[0]-c[0])<=3 and abs(q[2]-c[2])<=3 and -2<=c[1]-q[1]<=5]
    for i,l in enumerate(L):
        m=re.search(r'\]: (\w+) memory forgotten: OBSIDIAN at '+P+', its own break or place',l)
        b=re.search(r'\]: (\w+) native_break COMPLETED \[(.*?)'+P,l)
        if m: who,c,how=m[1],tuple(map(int,m.groups()[1:])),'memory'
        elif b and near(tuple(map(int,b.groups()[2:])),i): who,c,how=b[1],tuple(map(int,b.groups()[2:])),'break'
        else: continue
        W=L[max(0,i-60):i+90]; got=sum(bool(re.search(rf'\]: {who} picked up \d+ minecraft:obsidian',x)) for x in W)
        obs+=how=='memory'
        n=near(c,i)
        if not n or not got and how=='break': continue
        out=sum(f'{who} memory forgotten: PORTAL' in x and 'found changed' in x for x in L[i-3:i+12])
        st=[x for x in L[max(0,i-400):i+12] if f']: {who} native_break COMPLETED' in x or f']: {who} goal at' in x]
        rows.append((run,d.name,who,l[1:9],c,how,'picked up' if got else '-','portal cells gone %d'%out,(st[-1].split(' - ')[-1] if st else '?')[:110]))
seen=set()
for r in rows:
    k=r[:3]+(r[4],)
    if k in seen: continue
    seen.add(k); print(*r,sep=' | ')
print('games',games,'obsidian cells broken or placed by a player',obs,'beside a known portal',len(seen))
