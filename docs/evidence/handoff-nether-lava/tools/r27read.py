import re,sys,glob,os
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
def play(f):
    L=[re.sub(r'^.*?\(Kindred\) ','',l.rstrip()) for l in open(f,errors='replace')]
    o=None;t=0;ev=[]
    for l in L:
        m=re.search(r'Corpus scene (\S+) placed at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: o=tuple(int(x) for x in m.groups()[1:])
        m=re.search(r'asked again at tick (\d+)',l)
        if m: t=int(m[1]); T0=ev and ev[0][0] or t
        if re.match(r'(R[0-9a-f]+_\d|WAITING|F-25)',l) and re.search(r'R[0-9a-f]+_\d',l): ev.append((t,l))
    return o,ev
for f in sys.argv[1:]:
    p=S+f+'.log'
    if not os.path.exists(p): continue
    o,ev=play(p); t0=next((t for t,_ in ev if t),0)
    failed='required tests failed' in open(p,errors='replace').read()
    print('=====',f,'FAILED' if failed else 'passed','start tick',t0)
    last=None
    for t,l in ev:
        def rel(m): return '(%d,%d,%d)'%(int(m[1])-o[0],int(m[2])-o[1],int(m[3])-o[2])
        r=re.sub(r'(-?\d{5,}), (-?\d+), (-?\d{5,})',rel,l); r=re.sub(r'goal at (-?\d+) (-?\d+) (-?\d+)',lambda m:'goal@'+rel(m),r)
        r=re.sub(r'R[0-9a-f]+_\d','P',r)
        if re.search(r'asked again|planned a way|picked up|advancement|memory forgotten|served from|food in the bag|Kindred cost|futile|netherite held|leaves the player',r): continue
        k=re.sub(r'[-\d(),.]+','#',r)
        if k==last: continue
        last=k
        if os.environ.get('ONLY') and not re.search(os.environ['ONLY'],r): continue
        print('  +%5d %s'%(t-t0 if t else -1,r[:200]))
