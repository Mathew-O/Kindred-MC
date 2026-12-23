"""Sol's goals in order, place and wall time dropped: where two runs first choose differently."""
import re,sys
from pathlib import Path
O=Path('/tmp/claude-0/s/532408999086/scratchpad/tw/out')
def goals(n):
    out=[];tick=None
    for l in open(O/(n+'-stage')/'707-r1/console.txt',errors='replace'):
        m=re.search(r'\btick (\d+)',l)
        if m: tick=int(m[1])
        m=re.match(r'\[([\d:]+)\].*?\]: Sol goal at (-?\d+ -?\d+ -?\d+): (.*)',l)
        if m and (not out or out[-1][0]!=m[3].strip()): out.append((m[3].strip(),m[2],tick,m[1]))
    return out
N=sys.argv[1:]; G={n:goals(n) for n in N}
for a in N[:2]:
    for n in N:
        if n==a: continue
        x,y=G[a],G[n]; i=next((i for i,(p,q) in enumerate(zip(x,y)) if p[0]!=q[0]),None)
        print(f'{a}/{n}: same {i} goals\n   {x[i]}\n   {y[i]}')
