"""F-25c6k24e: the steps of NativeWayInGameTests' two near starts, Waynear and Wayeast, from the portal's level to the portal, from a server log: digs, waits for gravel, walks, flint picked up.

    python3 way_in_steps.py LOG...
"est" is a sum of 22 ticks a dig, 7 a wait, 8 a walk, 12 a flint and 82 for the portal and the walk into it; measured in six local plays, not in the logs read.
"""
import re,sys,collections,gzip
def play(f):
    t=(gzip.open(f,'rt',errors='replace') if f.endswith('gz') else open(f,errors='replace')).read()
    L=[l for l in t.split('\n') if re.search('Waynear|Wayeast',l)]; P=None; on=False; out=[]
    for l in L:
        m=re.search(r'the portal at (-?\d+), (-?\d+), (-?\d+), \d+ below',l)
        if m and P is None: P=tuple(map(int,m.groups()))
        g=re.search(r'Way(?:near|east) goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g and P:
            r=tuple(int(a)-p for a,p in zip(g.groups()[:3],P))
            if abs(r[0])<100 and r[1]<=1: on=True
            if on and abs(r[0])<100: out.append((r,g[4]))
        if on and P:
            m=re.search(r'memory forgotten: (\w+) at (-?\d+), (-?\d+), (-?\d+), (its own|reached)',l)
            if m: out.append(('gone',m[1],tuple(int(a)-p for a,p in zip(m.groups()[1:4],P)),m[5]))
        if 'WAYIN' in l: break
    return out
for f in sys.argv[1:]:
    o=play(f); digs=[re.search(r'(?:dig|clear) (-?\d+), (-?\d+), (-?\d+)',x[1]) for x in o if x[0]!='gone']
    n=sum(d is not None for d in digs); s=sum('settle' in x[1] for x in o if x[0]!='gone'); w=sum(bool(re.search('walk on|step down|stairs',x[1])) for x in o if x[0]!='gone')
    fl=sum('flint' in x[1] for x in o if x[0]!='gone'); own=collections.Counter(x[1] for x in o if x[0]=='gone' and x[3]=='its own')
    first=next(x[0] for x in o if x[0]!='gone')
    print(f.split('/')[-3:][0][:26],first,'digs',n,'settles',s,'walks',w,'flint',fl,'own breaks',dict(own),'est',n*22+s*7+w*8+fl*12+82)
