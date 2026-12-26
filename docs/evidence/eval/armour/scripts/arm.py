import sys,re,collections,random
exec(open('away.py').read().split("print('=E episodes'")[0])
B=('c72','c73','c74');AR=re.compile(r'\barmour (\d+)(?: piece\(s\) (\d+) point)?')
X=collections.defaultdict(lambda:[0,0]);cell=collections.defaultdict(lambda:[0,0]);unk=0;tot=0;mx=0;age=collections.Counter()
def bn(a): return '0' if a==0 else '1-3' if a<4 else '4-7' if a<8 else '8-11' if a<12 else '12+'
for b in B:
  for s in SEEDS:
    L,tick=load('../gc/d',b,s)
    for p in('Kindred','Sol','Echo'):
      own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b'+p+r'\b',l[:60])]; prev=own[0][0];arm=0;life=0;neth=False;ev=[]
      # what it wore: by each line that tells it; between two, the later one's when it is lower (taken off or worn out counts from the earlier), else the earlier
      for t,l in own:
        w='Nether' if neth else 'Overworld'; k=(w,'first' if life==0 else 'later',bn(arm)); d=max(0,t-prev); X[k][0]+=d;cell[k+((b,s),)][0]+=d;prev=t
        m=AR.search(l)
        a=int(m[2] or m[1]) if m else None
        if a is not None: mx=max(mx,a)
        if l.startswith(p+' died at'):
            k2=(w,'first' if life==0 else 'later',bn(a if a is not None else arm)); X[k2][1]+=1;cell[k2+((b,s),)][1]+=1; life+=1;arm=0;neth=False;continue
        if a is not None: arm=a
        if re.search(r'native_(equip|craft) COMPLETED \[.*chestplate',l) and 'Craft' not in l: arm=max(arm,6)
        m=re.search(r'steps through the portal from (\w+)',l)
        if m: neth=m[1]=='overworld'
print('most worn',mx)
for w in('Overworld','Nether'):
  for f in('first','later'):
    for a in('0','1-3','4-7','8-11','12+'):
      t,d=X[w,f,a]
      if t: print(w,f,a.ljust(5),'hours %.1f'%(t/72000),'deaths',d,'an hour %.2f'%(d*72000/t))
# bare against 4 or more, shuffled? hours stay; deaths redistributed within game, world and kind of life by hours
R=random.Random(1)
for w in('Overworld','Nether'):
  for f in('first','later'):
    G=[]
    for g in {k[3] for k in cell if k[0]==w and k[1]==f}:
        h0,d0=cell[w,f,'0',g];h1=sum(cell[w,f,a,g][0] for a in('4-7','8-11','12+'));d1=sum(cell[w,f,a,g][1] for a in('4-7','8-11','12+'))
        if h0 and h1 and d0+d1: G.append((h0,d0,h1,d1))
    o=sum(x[1] for x in G);ex=sum((x[1]+x[3])*x[0]/(x[0]+x[2]) for x in G); n=sum(sum(sum(R.random()<x[0]/(x[0]+x[2]) for _ in range(x[1]+x[3])) for x in G)>=o for _ in range(4000)); print(w,f,'within games: bare deaths',o,'expected by hours %.1f'%ex,'of',sum(x[1]+x[3] for x in G),'p %.4f'%(n/4000))
