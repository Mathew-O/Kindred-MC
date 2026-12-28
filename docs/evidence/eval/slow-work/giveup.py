from slow3 import *
tab=json.load(open('slowtab.json')); R=collections.Counter(); lost=collections.Counter(); games=collections.defaultdict(set); rows=[]
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    L,r=lines(b,s)
    for p in PL:
      G=goals(b,s,p); lit=r['players'][p]['stages'].get('portal_lit'); C=[]
      for t,x in L:
        m=re.match(p+r' native_cast COMPLETED \[Cast obsidian at (-?\d+), (-?\d+), (-?\d+)',x)
        if m: C.append((t,tuple(map(int,m.groups()))))
      U=[]
      for t,x in L:
        m=re.search(p+r' gives up the frame site at (-?\d+), (-?\d+), (-?\d+)(.*)',x)
        if not m: continue
        why=m[4]; k='reach' if 'refused: reach' in why else 'sight' if 'refused: sight' in why else 'its own obsidian' if 'obsidian}' in why else 'an ore or stone its pickaxe cannot take' if 'refused: tier' in why else 'no way back' if 'no way back' in why else 'time ran out' if 'ran out of time' in why else 'other: '+why[:50]
        at=tuple(map(int,m.group(1,2,3))); ob=len({c for q,c in C if q<=t and t-q<40000 and math.dist(c,at)<=6}); U.append((t,k,ob,at,why[:120])); R[k]+=1; lost[k]+=ob; games[k].add((b,s))
      if not U: continue
      a=U[0][0]; z=min([t for t in [lit or 1e9] if t>a] or [C[-1][0] if C else a]); z=min(z,r['ticksRun'],a+60000)
      sp=[q['tick'] for q in r['players'][p]['stuck'] if a<q['tick']-1800<z]
      dig=[q for q in tab['cast: digs, clears, mines for lava'] if q[:3]==[b,s,p] and a<=q[3]+1800<z]
      rows.append((b,s,p,len(U),sum(o for _,_,o,_,_ in U),len({c for _,c in C}),round(a),round(z),lit,len(sp),len(dig),[u[1][:14]+':'+str(u[2]) for u in U][:7]))
print({k:(v,'obsidian lost',lost[k],'games',len(games[k])) for k,v in R.most_common()})
for x in sorted(rows,key=lambda x:-x[4]): print(*x)
print('players',len(rows),'with obsidian lost',sum(x[4]>0 for x in rows),'stuck spells after the first give-up till lit',sum(x[9] for x in rows),'of them casting',sum(x[10] for x in rows))
print('   where obsidian lost: spells',sum(x[9] for x in rows if x[4]>0),'casting',sum(x[10] for x in rows if x[4]>0),'games',len({x[:2] for x in rows if x[4]>0}))
