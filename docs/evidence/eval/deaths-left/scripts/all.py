import sys,re,json,csv,collections,os,glob
sys.path.insert(0,'../gc'); sys.argv=['x','../gc']; os.chdir('/tmp/claude-0/s/532408999086/scratchpad/dd98')
from tl import load,THREAT,short,SKIP
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309')
def hpof(l):
    m=re.search(r'\bhealth ([\d.]+)',l) or re.search(r'\bat ([\d.]+) health',l); return float(m[1]) if m else None
def food(l):
    m=re.search(r'\bfood (\d+)',l); return int(m[1]) if m else None
FB=re.compile('fight back|Take cover|[Bb]ack off|outmatched|Run from|heal before')
R=[]
for s in SEEDS:
    L,tick=load('../gc/d','c74',s)
    for p in('Kindred','Sol','Echo'):
        own=[i for i,l in enumerate(L) if re.search(r'\b'+p+r'\b',l[:70])]
        prev=0;trip=None;ntr=0
        for a,i in enumerate(own):
            l=L[i]
            m=re.search(p+r' steps through the portal from (\w+): (.*)',l)
            if m:
                if m[1]=='overworld': ntr+=1; trip=dict(t=tick(i),line=m[2],n=ntr)
                else: trip=None
            m=re.match(p+r' died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)',l)
            if not m: continue
            T=int(m[5]); sp=[j for j in own[max(0,a-8000):a+1] if tick(j)>=max(prev,T-12000)]
            th=[j for j in sp if THREAT.search(L[j]) and tick(j)>=T-6000]; st=th[-1] if th else i
            for j in reversed(th):
                if tick(st)-tick(j)>300: break
                st=j
            h=[(tick(j),hpof(L[j]),food(L[j])) for j in sp if hpof(L[j]) is not None and p in L[j][:60]]
            pre=[x for x in h if x[0]<=tick(st)+5]; hp=pre[-1][1] if pre else None
            goals=[(j,re.sub(r'^\w+: (?:End: )?','',g[4])) for j in sp for g in [re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',L[j])] if g]
            work=[g for g in goals if g[0]<=st and not FB.search(g[1])] or [g for g in goals if not FB.search(g[1])]
            rp=f'../gc/a/c74/{s}/{s}/replays/world/{p}-{T}/replay.json'; j=json.load(open(rp)) if os.path.exists(rp) else {}
            inv=j.get('inventory',[]); inv=json.loads(inv) if isinstance(inv,str) else inv
            R.append(dict(s=s,p=p,T=T,pos=(int(m[1]),int(m[2]),int(m[3])),cause=m[4],info=m[6],start=tick(st)-T,hp=hp,food=pre[-1][2] if pre else None,work=work[-1][1] if work else '',dim=j.get('dimension','?')[10:],trip=trip,since=T-prev,inv=inv,rj=j,sp=[(tick(k)-T,L[k]) for k in sp],life=prev))
            prev=T;trip=None
if __name__=='__main__':
    print(len(R)); print(collections.Counter(r['dim'] for r in R)); print(collections.Counter(re.sub(r'^\w+ ','',r['cause'])[:34] for r in R if r['dim']!='overworld'))
    for r in R:
        if r['dim']!='overworld':
            near=max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['sp'] if t>=r['start'] for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0)
            print(r['s'],r['p'],r['T'],r['pos'],re.sub(r'^\w+ ','',r['cause'])[:60],'|',re.sub(r';.*','',r['info'])[:75],'| start',r['start'],'hp',r['hp'],'food',r['food'],'near',near,'|',r['work'][:70],'| trip',r['trip'] and (r['T']-r['trip']['t'],r['trip']['n'],r['trip']['line'][:150]))
