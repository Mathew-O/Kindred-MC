"""Every climb on its own blocks (F-25c4hg) followed to its end: own_blocks.py RUN DEATHS.csv      a RUN holds SEED/console.txt; the slow ones, the stranded and the dead by name"""
import re,csv,collections,json
import sys
S=sys.argv[1].rstrip('/')+'/'; D={}
for r in csv.DictReader(open(sys.argv[2])): D.setdefault((r['seed'],r['player']),[]).append((int(r['tick']),r['death'],r['world'],r['y']))
n=0;dead=[]
for s in '101 202 20261030 303 31102026 404 505 606 707 8675309'.split():
    ev=[];g=collections.defaultdict(list);t=0
    for l in open(S+s+'/console.txt',errors='replace'):
        m=re.search(r'again at tick (\d+)|\(tick (\d+)[),]',l)
        if m:t=max(t,int(m[1] or m[2]))
        m=re.search(r'F-25c4hg: (\w+) climbs by hand on its own blocks from (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+)',l)
        if m: ev.append((int(m[6]),m[1],tuple(map(int,m.group(2,3,4))),m[5]))
        m=re.search(r'\]: (\w+) goal at (\S+) (\S+) (\S+): (.*)',l)
        if m: g[m[1]].append((t,(int(m[2]),int(m[3]),int(m[4])),m[5]))
    for T,p,a,w in ev:
        n+=1
        aft=[x for x in g[p] if T<=x[0]]
        up=next((x[0]-T for x in aft if x[1][1]>=a[1]+3),None); mv=next((x[0]-T for x in aft if max(abs(x[1][0]-a[0]),abs(x[1][2]-a[2]),abs(x[1][1]-a[1]))>2),None)
        d=next((x for x in D.get((s,p),[]) if 0<=x[0]-T<=1200),None)
        wait=sum(b[0]-c[0] for c,b in zip(aft,aft[1:]) if 'waiting for a feasible step' in c[2] and c[0]<=T+(mv or 288000))
        if d or mv is None or mv>1200: print(s,p,T,a,w[:40],'| 3 up after',up,'| off the spot after',mv,'| waited %.1f min'%(wait/1200),'| dead',d)
        if d: dead.append((s,p,T))
print(n,'lines',len(dead),'dead within 1,200')
