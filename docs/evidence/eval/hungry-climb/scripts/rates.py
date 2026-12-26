from hp import *
# segments: consecutive goal lines of the errand's climb of one sort; a segment ends at the next goal line of another sort
E=collections.defaultdict(list)
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      seg=None
      for i,l in enumerate(L):
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l); dead=l.startswith(p+' died at')
        if not m and not dead: continue
        t=tick(i);g=m[4] if m else '';y=int(m[2]) if m else None;k=None
        if 'Climb toward the surface for food' in g: k='walk' if cat(g)=='WALK' else 'cut'
        if seg and k!=seg['k']:
            E[seg['k']+(' by hand' if seg['h'] else '')].append((t-seg['t'],(y if y is not None else seg['y'])-seg['y0'],seg['n'])); seg=None
        if k:
            if not seg: seg=dict(k=k,t=t,y0=y,h=False,n=0)
            seg['y']=y;seg['n']+=1;seg['h']|=k=='cut' and 'by hand' in g
for k,v in E.items():
    T=sum(x[0] for x in v);D=sum(x[1] for x in v);u=[x for x in v if x[1]>=4]
    q=sorted(x[0]/x[1] for x in u)
    print(f"{k}: {len(v)} stretches, {T} ticks ({T/72000:.1f} h), net {D} blocks up, {T/max(1,D):.0f} ticks a block over all; {len(u)} stretches that rose 4 or more: median {q[len(q)//2]:.0f}, quartiles {q[len(q)//4]:.0f} {q[3*len(q)//4]:.0f} ticks a block")
print('--- walkers: height, walked, stair')
for r in rows:
    if r['c0']!='WALK': continue
    ow=[l for t,l in r['lines'] if 'to daylight at' in l and t<=r['start']]
    h=None;st=None
    if ow:
        m=re.search(r'from .*?, (-?\d+), .*? to daylight at .*?, (-?\d+), .*?: (\d+) steps of',ow[-1]); h=int(m[2])-r['pos'][1]; st=int(m[3])
    if r['way'] and h is None: h=int(r['way'][0])
    s0=r['sets'][-1][0] if r['sets'] else None
    walked=0;g=r['goals']
    for a,c in zip(g,g[1:]+[(r['start'],None,'')]):
        if a[0]<r['start'] and cat(a[2])=='WALK' and 'hurt and out of food' in a[2]: walked+=min(c[0],r['start'])-a[0]
    lines=[l for t,l in r['lines'] if t>=r['start']]
    near=max([sum(map(int,re.findall(r'=(\d+)',x))) for l in lines for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0)
    print(r['b'],r['s'],r['p'],r['T'],'height',h,'way steps',st,'walk ticks',walked,'| digs',sum(x[1] for x in r['pk']),'needs',3*h if h else None,'blocks',r['blk'],'hp%.1f'%r['hp'],'near',near)
print('mobs near, by step'); c=collections.defaultdict(list)
for r in rows:
    near=max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['lines'] if t>=r['start'] for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0); c[r['c0']].append(near)
print({k:collections.Counter(v) for k,v in c.items()})
print('killers',{k:collections.Counter(re.sub(r'^\w+ (was )?','',r['cause'])[:22] for r in rows if r['c0']==k) for k in('WALK','CUT','LOOK','OTHER')})
print('F-25c6k30/35 lines in the spell',[(r['b'],r['s'],r['p'],r['T'],r['c0'],set(re.findall(r'F-25c6k3[056]\w*',' '.join(l for t,l in r['lines'] if t>=r['start'])))) for r in rows if re.search('F-25c6k3[056]',' '.join(l for t,l in r['lines'] if t>=r['start']))])
print('stopped moves, no fight',[(r['b'],r['s'],r['p'],r['T'],r['c0'],sum('CANCELLED: A hostile mob is attacking' in l for t,l in r['lines'] if t>=r['start']),sum('fight starts' in l for t,l in r['lines'] if t>=r['start'])) for r in rows if r['c0'] in('WALK','CUT') and sum('CANCELLED: A hostile mob is attacking' in l for t,l in r['lines'] if t>=r['start'])>=5])
