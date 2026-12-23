"""Ends as soon as a tenR run shows Sol dead by lava or burning within 1,200 ticks of leaving the portal, or when all ten have ended."""
import re,time
from pathlib import Path
O=Path('tw/out')
def early(n):
    c=O/f'{n}-stage/707-r1/console.txt'
    if not c.exists(): return None
    t=0;k0=left=None
    for l in open(c,errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: t=max(t,int(k[1]))
        if k0 is None and 'Sol has made the advancement [We Need to Go Deeper]' in l: k0=t
        if k0 is None: continue
        m=re.search(r'\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): ',l)
        if m and left is None and max(abs(int(m[1])-8),abs(int(m[3])-6))>5: left=t
        m=re.search(r'\]: Sol died at ([^:]*): (.*?) \(tick (\d+)',l)
        if m:
            d=int(m[3]); return (n,m[1],m[2],'crossed',k0,'left',left,'died',d) if re.search(r'lava|burn|fire|flames',m[2]) and (left is None or d-left<=1200) else None
while True:
    hit=[x for x in (early(f'tenR{i}') for i in range(1,11)) if x]
    if hit: print('EARLY',hit); break
    if (O/'tenR10-stage/707-r1/run.json').exists(): print('all ten ended, no early lava death'); break
    time.sleep(30)
