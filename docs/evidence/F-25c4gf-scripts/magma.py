import re,collections
from ep import load,SEEDS
c=collections.Counter(); dur=[]; loss=[]; dead=0
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,t=load(f'{b}/{s}/{s}/console.txt'); op={}
    for i,l in enumerate(L):
      m=re.match(r'(Kindred|Sol|Echo) hazard spell at (\S+), (\S+), (\S+) in (\S+): .*saw magma_block under it.*?retreat cells: (.*?)(; lava|$)',l)
      if m:
        cells=dict(re.findall(r'(north|south|east|west|northeast|northwest|southeast|southwest) (free|floor magma_block|[^,]*)',m[6]))
        fr=[k for k in('north','south','east','west') if cells.get(k)=='free']
        two=any(a in fr and d in fr for a in('north','south') for d in('east','west'))
        op[m[1]]=(t(i),two); c['corner between two free' if two else 'one side free' if fr else 'none free']+=1; c[m[5]]+=1
      m=re.match(r'(Kindred|Sol|Echo) hazard spell over .* after (\d+) ticks',l)
      if m and m[1] in op: dur.append(int(m[2])); op.pop(m[1])
      if re.search(r'^(Kindred|Sol|Echo) died at.*floor was lava',l): c['died',b]+=1
print('@',c); dur.sort(); print('@ticks',dur[len(dur)//2],dur[-5:],len(dur))
