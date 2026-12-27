from gu29 import *
H=re.compile(r'health (\d+(?:\.\d+)?)|\((\d+\.\d) health')
CL=re.compile(r'(?:clear|open its way at|cut|step|STONE at|\w+ at) (-?\d+), (-?\d+), (-?\d+)')
pls={}; out=[]
for i,r in enumerate(R):
    run='t76' if r['batch']=='main-t76' else 'e15'; k=(run,r['seed']); n=r['player']
    if k not in pls: pls[k]=T.players(Path(run)/r['seed'])
    p=pls[k][n]; t=int(r['tick']); a=t-int(r['ticks_of_trouble'] or 0); born=max([x for x in p.deaths if x<t-1],default=0)
    broke=set(); hs=[]
    for y,x in p.lines:
        if y>t or y<born or not x.startswith(n): 
            continue
        if ('its own break' in x) or 'native_break COMPLETED' in x and 'clear' in x or 'native_break COMPLETED' in x:
            m=re.search(r'(-?\d+), (-?\d+), (-?\d+)',x)
            if m: broke.add(tuple(map(int,m.groups())))
        m=H.search(x)
        if m and ('hurt fast' in x or 'fight starts' in x or ' health)' in x): hs.append((y,float(m[1] or m[2])))
    # since when under ten
    since=None
    for y,h in hs:
        if y>=a: break
        if h>=10: since=None
        elif since is None: since=y
    hung=[q[0] for q in p.goals if born<=q[0]<a and 'hurt and out of food' in q[2]]
    # contiguous hungry spell: last run without 6000 gap
    s2=None
    for y in reversed(hung):
        if s2 is None or s2-y<=3000: s2=y
        else: break
    st=min([v for v in (since,) if v is not None],default=None)
    st=st if st is not None else s2
    G=[q for q in p.goals if a-1200<=q[0]<=a][-14:]
    own=[any((int(q[1][0]),int(q[1][1])+d,int(q[1][2])) in broke for d in(0,1)) for q in G]
    act=collections.Counter()
    if st is not None:
        q=C.Piece(p,st,a)
        for w,v in q.time.items():
            act[re.sub(r'(clear|toward|at) -?\d.*','',re.sub(r' \(tried.*','',w.split(' - ')[-1]))[:46]]+=v
    fs=[(y,x) for y,x in p.lines if a-300<=y<=t and x.startswith(n) and re.search('fight starts|hurt fast',x)]
    print(f'## {i} {r["batch"][-3:]} {r["seed"]} {n} {t} {r["death"]} | under10 {"" if st is None else round((a-st)/1200,1)} min (health lines {len(hs)}, hungry since {None if s2 is None else round((a-s2)/1200,1)}) | own-dug {sum(own)}/{len(own)} |',[(k,round(v/1200,1)) for k,v in act.most_common(3)])
    for y,x in fs[:2]: print('    ',y-t,x[len(n)+1:][:200])
    L=None
    for q in [q for q in p.goals if a-900<=q[0]<=t][-60:]:
        s=re.sub(r' \(tried.*','',q[2].split(': ',1)[-1])[:88]; 
        if s.split(' at ')[0][:34]!=L and True: print('      ',round(q[0]-t),tuple(map(int,q[1])),s); 
        L=s.split(' at ')[0][:34]
