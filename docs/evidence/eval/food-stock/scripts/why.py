from food import *
print('=Y')
C=collections.defaultdict(collections.Counter); cost=collections.Counter();gain=collections.Counter();first=[];nev=0;sp=collections.Counter()
for (b,s,p,n),v in V.items():
    P=v['P']; k='first' if v['first'] else 'later'
    # time with an empty bag, second by second, by what the floor last said within 3 seconds; else by the goal then
    last=(None,-9e9);g=(None,-9e9);prev=v['t0'];empty=True;neth=False
    for t,l in v['ev']:
        d=min(t-prev,1200)
        if d>0 and empty:
            C[k]['in the Nether' if neth else (last[0] if prev-last[1]<=60 else 'floor silent: '+(g[0] or 'none'))]+=d
        prev=t
        m=re.match(p+r' food in the bag: (\d+)',l)
        if m: empty=int(m[1])==0
        m=re.search(r'through the portal from (\w+)',l)
        if m: neth=m[1]=='overworld'
        m=re.match(p+r' food floor: \d+ of \d+ edible, (.*)',l)
        if m:
            w=m[1]; last=(re.sub(r'.*not offered \((below ground|in a pit|hurt|night|casting|its crossing held)[^)]*.*',r'not offered: \1',w) if 'not offered' in w else 'offered: one look spent' if 'look spent' in w else 'offered: no game in sight' if 'nothing' in w else 'offered: a step given',t)
        m=re.match(p+r' goal at -?\d+ -?\d+ -?\d+: (.*)',l)
        if m:
            w=m[1]; g=('hurt and out of food' if 'hurt and out' in w else 'stage '+re.sub(r'^End: ','',w).split(':')[0][:16],t)
    # the cost: ticks at steps for food, and points got
    W=v['W']+[(v['t1'],'')]
    for a,c in zip(W,W[1:]):
        w=a[1]; f='hurt and out of food' if 'hurt and out' in w else 'stock, game at hand' if re.search('[Ff]ood stock|Stock|Hunt |Approach (cow|pig|sheep|chicken|rabbit)|Pick up food',w) else 'looking, floor or crossing' if re.search('for animals|Food for the run|Food before|To where it last saw game|where it saw animals|[Ff]ish',w) else None
        if f:
            cost[f]+=min(600,c[0]-a[0]); 
            q=[x for t,x in P if t<=c[0]+20][-1]-[x for t,x in P if t<=a[0]][-1]
            gain[f]+=max(0,q)
    z=[t for t,x in P if x>0]; L=v['t1']-v['t0']
    if z: first.append((k,(z[0]-v['t0'])/1200))
    else: sp[k,'never any']+=1
    sp[k,'lives']+=1
for k in C:
    t=sum(C[k].values()); print(k,'empty bag hours',round(t/72000,1)); 
    for w,x in C[k].most_common(14): print('   %.2f %5.1f h'%(x/t,x/72000),w)
print('cost, hours and points',{f:(round(cost[f]/72000,1),gain[f],'min a point %.1f'%(cost[f]/1200/max(1,gain[f]))) for f in cost}); print(sp)
for k in('first','later'):
    q=sorted(m for a,m in first if a==k); print(k,'minutes to the first food, median',round(q[len(q)//2],1),'n',len(q))
lat=[v for v in V.values() if not v['first'] and v['dead']]; q=sorted((v['t1']-v['t0'])/1200 for v in lat); print('later lives that ended in a death',len(lat),'median min',q[len(q)//2])
