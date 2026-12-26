from hp import *
W=[r for r in rows if r['c0']=='WALK']; C=[r for r in rows if r['c0']=='CUT']
def has(r,p): return sum(int(x.rsplit('x',1)[1]) for x in r['inv'] if re.fullmatch(p,x.rsplit('x',1)[0]))
def craft(r):
    st=has(r,'stick'); pl=has(r,'.*_planks'); lg=has(r,'.*_(log|wood|stem)'); tb=has(r,'crafting_table'); co=has(r,'cobblestone|cobbled_deepslate|blackstone')
    wood=pl+4*lg; need=(0 if st>=2 else 2)+(0 if tb else 4)
    return co>=3 and wood>=need, dict(stick=st,planks=pl,logs=lg,table=tb,cobble=co)
print('--- no pickaxe: could one be made of its bag (3 cobble, 2 sticks, a table)')
for name,S in(('WALK',W),('CUT',C),('LOOK',[r for r in rows if r['c0']=='LOOK']),('OTHER',[r for r in rows if r['c0']=='OTHER'])):
    N=[r for r in S if not r['pk']]; print(name,'none held',len(N),'of',len(S),'could make',sum(craft(r)[0] for r in N),'no wood at all',sum(craft(r)[1]['planks']+craft(r)[1]['logs']+craft(r)[1]['stick']==0 for r in N))
for r in W+C:
    if not r['pk']: print('  ',r['b'],r['s'],r['p'],r['T'],r['c0'],craft(r))
print('--- walls at the last hurt')
for r in W+C:
    h=[(t,l) for t,l in r['lines'] if 'hurt fast' in l and t>=r['start']-5]
    print('  ',r['c0'],r['b'],r['s'],r['p'],r['T'],[re.sub(r'.*?by (.*?); health ([\d.]+).*?light (\d+).*?(\d) of 4.*',r'\1 hp\2 light\3 shut\4',l)[:70] for t,l in h][-3:])
# rates over all climbs for food
print('--- rates')
G=collections.defaultdict(lambda:[0,0,0,0]); lens=[]
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      pr=None; pick=None
      for i,l in enumerate(L):
        if not l.startswith(p+' ') : continue
        m=re.match(p+r' its own way back from .*?, (-?\d+), .*? to daylight at .*?, (-?\d+), .*?: (\d+) steps of',l)
        if m: lens.append((int(m[2])-int(m[1]),int(m[3])))
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if not m: continue
        t=tick(i);y=int(m[2]);g=m[4];k=None
        if 'Climb toward the surface for food' in g: k='walk' if cat(g)=='WALK' else 'cut by hand' if 'by hand' in g else 'cut'
        if pr and pr[2] and pr[2]==k and 0<=t-pr[0]<=600: e=G[k];e[0]+=t-pr[0];e[1]+=y-pr[1];e[2]+=max(0,y-pr[1]);e[3]+=1
        pr=(t,y,k)
for k,(t,dy,up,n) in G.items(): print(k,'ticks',t,'net rise',dy,'ticks a block of net rise',round(t/max(1,dy),1),'pairs',n)
lens=[x for x in lens if x[0]>3]; lens.sort(); q=sorted(b/a for a,b in lens); print('own way back: n',len(lens),'steps per block of height median',q[len(q)//2],'quartiles',q[len(q)//4],q[3*len(q)//4]); 
