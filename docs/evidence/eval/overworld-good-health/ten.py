# For the ten deaths that fought two or more first: under ground or not, and how far it stood from its own dig at the start
# (F-25c6k35's reach: its own dig within 6 across and 4 up or down; the dig as reach.py reads it, the 6,000 ticks before).
import json,re,sys
import os
S='./'  # where the batches are unpacked (see the page)
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'facts.py')).read().split('out=[]')[0])
DUG=re.compile(r"native_break COMPLETED \[.*?(?:clear|dig|Dig|Mine).*?(-?\d+), (-?\d+), (-?\d+)")
F=json.load(open(S+'facts.json'))
def first(o): return next((a.split(' ')[0] for a,d in o['ans'] if re.match(r"(Fight|Back off|Take cover|Run|Hold|Hole up|Dig in)",a)),None)
base={'c16A':'e16a','c16B':'gz2','c17':'e17'}
rows=[]
for o in F:
    if o['reach'] or float(o['h0'])<14 or first(o)!='Fight' or max(o['m0'] or 0,o['m10'] or 0)<2: continue
    f,L,tk=lines(base[o['arm']],o['seed']); nm=o['name']; T=o['tick']; t0=T-o['dur']
    pos=None; cells=[]; sky=None; y=None
    for i,l in enumerate(L):
        if tk[i] is None or tk[i]<t0-6000 or tk[i]>T: continue
        if f"]: {nm} " not in l and f"[{nm}" not in l and nm not in l: continue
        m=DUG.search(l)
        if m and nm in l: cells.append(tuple(map(int,m.groups())))
        g=re.search(rf"\]: {nm} goal at (-?\d+) (-?\d+) (-?\d+)",l)
        if g and tk[i]<=t0+20: pos=tuple(map(int,g.groups()))
    d=min((max(abs(pos[0]-x),abs(pos[2]-z)) for x,yy,z in cells if abs(pos[1]-yy)<=4),default=None) if pos else None
    dany=min((max(abs(pos[0]-x),abs(pos[2]-z),abs(pos[1]-yy)) for x,yy,z in cells),default=None) if pos else None
    rows.append((o['arm'],o['seed'],nm,T,o['killer'],o['sky'],pos[1] if pos else None,len(cells),d,dany))
    print(*rows[-1])
json.dump(rows,open(S+'ten.json','w'))
