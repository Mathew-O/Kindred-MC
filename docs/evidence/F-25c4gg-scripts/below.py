"""Work below ground in the Overworld, by night and by day: hours, fights begun, hits taken fast and deaths, for each player hour. The clock is nights.csv's."""
import csv,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
NI=list(csv.DictReader(open('nights.csv'))); H=collections.Counter(); C=collections.Counter(); G=collections.defaultdict(lambda:collections.Counter())
IDLE=re.compile(r'aylight|shelter for the night|Seal the shelter|its bed|Asleep|waiting for a feasible')
FIGHT=re.compile(r'fight back|outmatched|Take cover|[Bb]ack off|Run from')
for b,s in sorted({(r['batch'],r['seed']) for r in NI}):
    L,tick=load('../zom/d',b,s); N=[(int(r['dusk']),int(r['end'])) for r in NI if (r['batch'],r['seed'])==(b,s)]
    def night(t): return any(a<=t<e for a,e in N)
    cur={};neth=set()
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
        if not m: continue
        p,q=m[1],m[2]
        z=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',q); t=None
        if z or q.startswith('died at') or 'steps through the portal' in q or 'fight starts with' in q or q.startswith('hurt fast'):
            t=tick(i); k=cur.get(p)
            if k and p not in neth:
                a,y,w=k; d=min(t-a,1200)
                if d>0: H[w,'below' if y<50 else 'above','night' if night(a) else 'day']+=d
                if d>0: G[b,s][w,'below' if y<50 else 'above','night' if night(a) else 'day','h']+=d
        if z:
            y=int(z[2]); w='shut' if IDLE.search(z[4]) else cur[p][2] if FIGHT.search(z[4]) and p in cur else 'work'; cur[p]=(t,y,w)
        elif t is not None and p in cur and p not in neth:
            a,y,w=cur[p]; key=(w,'below' if y<50 else 'above','night' if night(t) else 'day')
            e='fight' if 'fight starts' in q else 'hurt' if q.startswith('hurt fast') else 'death' if q.startswith('died') else None
            if e: C[key+(e,)]+=1; G[b,s][key+(e,)]+=1
            cur[p]=(t,y,w)
        if 'steps through the portal from overworld' in q: neth.add(p)
        elif 'steps through the portal from' in q: neth.discard(p); cur.pop(p,None)
        elif q.startswith('died at'): neth.discard(p); cur.pop(p,None)
for k in sorted(H,key=lambda k:-H[k]):
    h=H[k]/72000; print(f"{k[0]:5}{k[1]:6}{k[2]:6} {h:6.1f} h | fights {C[k+('fight',)]:4} = {C[k+('fight',)]/h:5.2f}/h | hurt fast {C[k+('hurt',)]:4} = {C[k+('hurt',)]/h:5.2f}/h | deaths {C[k+('death',)]:3} = {C[k+('death',)]/h:5.3f}/h")
hi=lo=0
for g in G.values():
    n,d=g['work','below','night','h'],g['work','below','day','h']
    if n>7200 and d>7200:
        x,y=g['work','below','night','fight']/n,g['work','below','day','fight']/d; hi+=x>y; lo+=x<y
print('games where fights an hour below are more by night:',hi,'fewer:',lo)
