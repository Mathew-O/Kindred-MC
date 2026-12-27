import sys,re,collections,json,os
sys.argv=['x','.'];sys.path.insert(0,'.')
from tl import load,THREAT
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309')
FB=re.compile('fight back|Take cover|[Bb]ack off|outmatched|Run from|heal before')
def cat(g):
    if re.search('own way back|back the way it came|to the wall',g): return 'WALK'
    if 'Climb' in g: return 'CUT'
    return 'LOOK' if 'hurt and out of food' in g else 'OTHER'
R=[];tot=collections.Counter()
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      own=[i for i,l in enumerate(L) if l.startswith(p+' ')or re.search(r'^F-[\w-]+: '+p+r'\b',l) or l.startswith(p+':')]
      prev=0
      for a,i in enumerate(own):
        m=re.match(p+r' died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)',L[i])
        if not m: continue
        T=int(m[5]); sp=[j for j in own[max(0,a-6000):a+1] if tick(j)>=max(prev,T-12000)]; prev=T; tot[b]+=1
        th=[j for j in sp if THREAT.search(L[j]) and tick(j)>=T-6000]; st=th[-1] if th else i
        for j in reversed(th):
            if tick(st)-tick(j)>300: break
            st=j
        goals=[]
        for j in sp:
            r=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',L[j])
            if r and not FB.search(r[4]): goals.append((j,tick(j),(int(r[1]),int(r[2]),int(r[3])),r[4]))
        if not goals: continue
        bef=[g for g in goals if g[0]<st]; g0=(bef or goals)[-1]; g1=goals[-1]
        doing=re.search(r'doing "(.*?)" in "(.*?)"',m[6])
        if not('hurt and out of food' in g0[3] or 'hurt and out of food' in g1[3] or doing and 'hurt and out of food' in doing[2]): continue
        sets=[j for j in sp if 'sets out hurt and out of food' in L[j] and tick(j)<=T]
        R.append(dict(b=b,s=s,p=p,T=T,pos=tuple(map(int,m.group(1,2,3))),cause=m[4],info=m[6],start=tick(st),g0=g0,g1=g1,c0=cat(g0[3]),c1=cat(g1[3]),sets=[(tick(j),L[j]) for j in sets],goals=[(t,q,x) for _,t,q,x in goals],lines=[(tick(j),L[j]) for j in sp]))
if __name__=='__main__':
    print('all deaths',tot,'on errand',collections.Counter(r['b'] for r in R))
    print('before threat',collections.Counter((r['b'],r['c0']) for r in R)); print('all',collections.Counter(r['c0'] for r in R),'last goal',collections.Counter(r['c1'] for r in R))
    for r in R:
        rp=f"a/{r['b']}/{r['s']}/{r['s']}/replays/world/{r['p']}-{r['T']}/replay.json"
        print('\n#',r['b'],r['s'],r['p'],r['T'],r['pos'],r['cause'][:60],'|',r['info'][:90],'| replay',os.path.exists(rp))
        print('   before(',r['start']-r['T'],'):',r['c0'],r['g0'][2],r['g0'][3][:150]); print('   last(',r['g1'][1]-r['T'],'):',r['c1'],r['g1'][3][:150])
        if r['sets']: t,l=r['sets'][-1]; print('   sets out',t-r['T'],l[l.index('health'):][:260])
