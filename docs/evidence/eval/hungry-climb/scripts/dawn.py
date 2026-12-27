exec(open('hour.py').read().split("E=collections.defaultdict")[0])
# search on top at 10 health or less (last health known), by 500 ticks from first light; first light = tick 0 of the day, and what came before it apart
X=collections.Counter();U=0
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      hp=20.0;pg=None
      for i,l in enumerate(L):
        if p not in l[:60]: continue
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l); dead=l.startswith(p+' died at')
        if m or dead:
            t=tick(i)
            if pg is not None:
                for u in range(pg[0],min(t,pg[0]+600),10):
                    if pg[1] is not None and pg[1]<=10: X[s=='404',(u%24000)//500*500]+=10
            pg=(t,hp) if m and 'hurt and out of food' in m[4] and cat(m[4])=='LOOK' else None
        h=hpof(l) if (l.startswith(p) or l.startswith('F-')) else None
        if h is not None: hp=h
        if dead: hp=20.0
K=[r for r in rows if r['c0']=='LOOK']; D=collections.Counter((r['s']=='404',(r['T']%24000)//500*500) for r in K); KS=collections.defaultdict(list)
for r in K: KS[r['s']=='404',(r['T']%24000)//500*500].append(re.sub(r'^\w+ (was )?','',r['cause'])[:14])
print('==W')
for g in(True,False):
    print('404' if g else 'the other nine')
    for h in list(range(0,4000,500)): print('  ',h,'ticks',X[g,h],'deaths',D[g,h],'per hour %.1f'%(D[g,h]*72000/max(1,X[g,h])),KS[g,h])
    for nm,a,z in(('4000-12000',4000,12000),('12000-24000',12000,24000),('0-1500',0,1500),('1500-3000',1500,3000),('3000-12000',3000,12000)):
        e=sum(v for (q,h),v in X.items() if q==g and a<=h<z);d=sum(v for (q,h),v in D.items() if q==g and a<=h<z); print('  ',nm,'ticks',e,'deaths',d,'per hour %.1f'%(d*72000/max(1,e)))
print('404 deaths distinct mornings',len({(r['b'],r['T']//24000) for r in K if r['s']=='404' and r['T']%24000<3000}),'of',sum(r['s']=='404' and r['T']%24000<3000 for r in K))
