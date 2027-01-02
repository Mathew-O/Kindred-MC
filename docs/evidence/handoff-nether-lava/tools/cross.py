import re,glob,collections
D='/tmp/claude-0/s/972100221791/scratchpad/c12r/'
TK=re.compile(r'\btick (\d+)'); rows=[]
for f in sorted(glob.glob(D+'*.log')):
    seed=f.split('6927f5d-')[1].split('-')[0]; L=open(f,errors='replace').read().split('\n')
    ticks=[(i,int(m.group(1))) for i,l in enumerate(L) for m in [re.search(r'(?:asked again at tick |\(tick )(\d+)',l)] if m]
    def at(i,after=False):
        import bisect
        k=bisect.bisect_left(ticks,(i,0)); a=ticks[k-1] if k else None; b=ticks[k] if k<len(ticks) else None
        if a and b: return a[1]+(b[1]-a[1])*(i-a[0])/(b[0]-a[0]), b[1]-a[1]
        return (a or b)[1], 9999
    for i,l in enumerate(L):
        m=re.search(r'(\w+) steps through the portal from overworld: food (\d+), saturation ([\d.]+), food held (.*?) \(F-25c6j\)',l)
        if not m: continue
        n=m.group(1); t,gap=at(i)
        # last own floor line and last own health, with ticks
        fl=None; hp=None
        for j in range(i,max(0,i-60000),-1):
            if not fl:
                q=re.search(n+r' food floor: (.*?)\(F-25c4ea\)',L[j])
                if q and ('not offered' in q.group(1) or 'before going through' in q.group(1)): fl=(q.group(1),t-at(j)[0])
            if not hp:
                q=re.search(r'INFO\]: '+n+r' fight (?:starts|ends).*?: health ([\d.]+)',L[j])
                if q: hp=(float(q.group(1)),t-at(j)[0])
            if fl and hp: break
        die=None
        for j in range(i,len(L)):
            q=re.search(n+r' died at [^:]*: (.*?) \(tick (\d+)',L[j])
            if q: die=(int(q.group(2))-t,q.group(1)); break
        back=None
        for j in range(i+1,len(L)):
            if n+' steps through the portal from the_nether' in L[j]: back=at(j)[0]-t; break
        rows.append((seed,n,round(t),gap,int(m.group(2)),float(m.group(3)),m.group(4),fl,hp,die,back))
for r in rows:
    seed,n,t,gap,food,sat,held,fl,hp,die,back=r
    print(f"{seed:9}{n:8} t={t:6} food {food:2} sat {sat:3} held {held[:22]:22} | floor {('HURT' if '(hurt)' in fl[0] else 'nothurt') if fl else '-':7} {round(fl[1]) if fl else -1:6} ago | hp {hp[0] if hp else -1:4} {round(hp[1]) if hp else -1:6} ago | die {round(die[0]) if die else -1:6} {die[1][:44] if die else ''} | back {round(back) if back else '-'}")
print(len(rows))
print('=====')
from math import comb
def fisher(a,b,c,d): # P(group1 deaths >= a)
    n1,n2,k=a+b,c+d,a+c; N=n1+n2
    return sum(comb(n1,x)*comb(n2,k-x) for x in range(a,min(n1,k)+1) if 0<=k-x<=n2)/comb(N,k)
use=[r for r in rows if r[2]<=288000-6000]; print('usable',len(use),'left out',[(r[0],r[1],r[2]) for r in rows if r not in use])
def dead(r): return bool(r[9]) and r[9][0]<=6000
def bucket(r):
    fl=r[7]
    if fl and fl[1]<=21: return 'hurt (<12)' if '(hurt)' in fl[0] else '12 or more'
    return 'not known'
def tab(key):
    d=collections.OrderedDict()
    for r in use: d.setdefault(key(r),[0,0])[0 if dead(r) else 1]+=1
    for k,v in sorted(d.items()): print('  ',k,'died',v[0],'of',sum(v))
    return d
print('all',sum(map(dead,use)),'of',len(use)); 
h=tab(bucket); a=h['hurt (<12)']; b=h['12 or more']; print('fisher hurt worse',round(fisher(a[0],a[1],b[0],b[1]),3))
f=tab(lambda r:'food %s'%('0-9' if r[4]<10 else '10-17' if r[4]<18 else '18-20'))
e=tab(lambda r:'holds none' if r[6]=='none' else 'holds food'); print('fisher none worse',round(fisher(*e['holds none'],*e['holds food']),3))
g=tab(lambda r:'low food' if r[4]<18 else 'fed'); print('fisher <18 worse',round(fisher(*g['low food'],*g['fed']),3))
tab(lambda r:'first' if not any(q[0]==r[0] and q[1]==r[1] and q[2]<r[2] for q in use) else 'again')
print(collections.Counter(re.sub(r'^\w+ ','',r[9][1]) for r in use if dead(r)))
