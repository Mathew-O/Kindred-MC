import re,sys,math
from collections import defaultdict,Counter
O=sys.argv[1]
NEAR=re.compile(r'End: Blaze rods: Look for blazes about the fortress - ((Explore|Make a way|Cut through) (north|south|east|west) for blazes|Walk along the fortress for blazes|Make a way onto the fortress|(Walk to|Wait by) the blaze spawner)')
G=re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
sec=lambda t:int(t[:2])*3600+int(t[3:5])*60+int(t[6:8])
sees=defaultdict(list);near=defaultdict(list);ev=[];br=defaultdict(list)
for l in open(O+'/console-snap.txt',errors='replace'):
    b=l.split(']: ',1)[-1].rstrip(); t=l[1:9]
    m=re.match(r'(\w+) sees a fortress at (-?\d+), (-?\d+), (-?\d+)',b)
    if m: sees[m[1]].append((t,tuple(map(int,m.groups()[1:])))); ev.append((t,b))
    if re.match(r'\w+ (died at|steps through the portal)',b): ev.append((t,b[:200]))
    if re.search(r'(?i)(sees|seen|fight|hit|spawner)',b) and re.search(r'(?i)\bblaze\b(?! rods)|spawner',b) and 'goal at' not in b and 'WAITING' not in b and 'sets aside' not in b: ev.append((t,'* '+b[:190]))
    m=G.match(l)
    if m:
        g=(t,(int(m[3]),int(m[4]),int(m[5])),m[6])
        if 'End: Blaze rods' in m[6]: br[m[2]].append(g)
        if NEAR.search(m[6]): near[m[2]].append(g)
for p in near:
    n=near[p]; runs=[[n[0]]]
    for a,b in zip(n,n[1:]):
        (runs[-1].append(b) if sec(b[0])-sec(a[0])<=120 else runs.append([b]))
    print('==',p,'near lines',len(n),'sees',sees[p])
    for r in runs:
        S0=[s for s in sees[p] if s[0]<=r[0][0]]; s=S0[-1] if S0 else None
        if not s: print('   stretch',r[0][0],r[-1][0],len(r),'no own sighting; pos',r[0][1],r[-1][1]); continue
        d=[math.dist(x[1],s[1]) for x in r]; h=[math.hypot(x[1][0]-s[1][0],x[1][2]-s[1][2]) for x in r]
        print('   stretch %s to %s, %d lines; last brick %s; dist min %.0f max %.0f, flat max %.0f'%(r[0][0],r[-1][0],len(r),s[1],min(d),max(d),max(h)))
    k=Counter(re.sub(r'-?\d+','N',re.sub(r' \(tried.*','',x[2]))[len('End: Blaze rods: Look for blazes about the fortress - '):] for x in n)
    print('   ',k.most_common(8))
    al=[x[2] for x in br[p]]
    for s in ('Walk to the fortress','Walk along the fortress for blazes','Make a way onto the fortress','Make a way to the fortress','Walk to the blaze spawner','for blazes'): print('     given',s,sum(s in a for a in al))
print('EVENTS'); ev=[e for e in ev if e[0]>='13:40'];
last=None
star=Counter(re.sub(r'-?\d+(\.\d+)?','N',e[1]) for e in ev if e[1][0]=='*')
for e in ev:
    if e[1][0]!='*': print(' ',*e)
print('BLAZE LINES'); [print(' ',n,x) for x,n in star.most_common(15)]
