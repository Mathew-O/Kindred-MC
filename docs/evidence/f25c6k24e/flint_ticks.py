"""F-25c6k24e: ticks from the portal's level into the portal, by digs, waits, walks and flint, from a server log with a line a tick.

    python3 flint_ticks.py LOG...
Reads "WAYTICK name tick x, y, z goal", a line a scratch copy of NativeWayInGameTests wrote whenever the goal or cell changed; no log of the game or of CI has it.
"""
import re,sys,collections,glob
def cat(s):
    if 'flint' in s: return 'flint'
    if 'settle' in s: return 'settle'
    if re.search(r': (dig|clear) ',s): return 'dig'
    if 'Wait in the portal' in s: return 'portal'
    if 'Walk into' in s: return 'walk in'
    return 'step'
for f in sys.argv[1:]:
    ev=collections.defaultdict(list); T={}
    for l in open(f,errors='replace'):
        m=re.search(r'WAYTICK (\w+) (\d+) (-?\d+, -?\d+, -?\d+) (.*)',l)
        if m: ev[m[1]].append((int(m[2]),m[3],m[4]))
        m=re.search(r'WAYIN (\w+) in (\d+) ticks after it came to its level \(tick (\d+)\)',l)
        if m: T[m[1]]=(int(m[2]),int(m[3]))
    for n,(ins,lev) in T.items():
        e=ev[n]; c=collections.Counter(); k=collections.Counter(); last=None
        for (a,p,s),(b,_,_) in zip(e,e[1:]+[(lev+ins,0,0)]):
            q=cat(s); c[q]+=b-a
            if s!=last: k[q]+=1
            last=s
        print(f[-16:-11],n,'foot',e[0][1],'total',ins,' '.join(f'{q}:{c[q]}/{k[q]}' for q in('dig','settle','step','flint','walk in','portal')))
