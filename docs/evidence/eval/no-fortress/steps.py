"""What the search's ticks go to, step by step (F-25c6v3): steps.py ROWS.json STEPS.json RUN ...   ROWS.json is search.py's; STEPS.json is written for ground.py."""
import sys,os,re,json,math,collections,statistics as S
sys.dont_write_bytecode=True
sys.path[:0]=[os.path.dirname(os.path.abspath(__file__))]
import search as Q
rows={(r['batch'],r['seed'],r['player'],r['began']):r for r in json.load(open(sys.argv[1])) if not r['short']}
KIND=lambda a:next((k for k in('Explore','Cut through','Make a way','Climb above','Look round') if (' - '+k) in a),'x')
def step(a):
  m=re.search(r' for (?:a )?fortress(?:: ([a-z ]+))?',a.split(' - ')[-1]); return (m[1] or 'walk').strip() if m else 'other'
act=collections.Counter(); gap=collections.Counter(); n=collections.Counter(); ends=collections.Counter(); other=collections.Counter(); gain=collections.defaultdict(float); tk=collections.Counter(); inter=collections.Counter(); lens=collections.defaultdict(list); gaps=collections.defaultdict(list)
dump=[]
for run in sys.argv[3:]:
  b=os.path.basename(run.rstrip('/'))
  for g in Q.games([run]):
    for t in g.trips:
      r=rows.get((b,g.seed,t['player'],t['began']))
      if not r: continue
      t0,t1=t['began'],t['began']+r['ticks']; ev=[(u,x) for u,x,_ in g.own[t['player']] if t0<=u<=t1]
      port=list(map(int,r['portal'].split())); cur=None; done=None; first=True
      for u,x in ev:
        m=re.match(r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
        if m:
          p=(int(m[1]),int(m[2]),int(m[3])); a=m[4]
          if cur:
            k=(cur[2],cur[3]); T=u-cur[0]; e=(done if done is not None else u); act[k]+=e-cur[0]; gap[k]+=u-e; n[k]+=1; tk[k]+=T; lens[k].append(T); gaps[k].append(u-e); dump.append((b,g.seed,t['player'],t0,cur[0],u,cur[1],p,cur[2],cur[3],cur[4],done is not None))
            gain[k]+=math.dist((p[0],p[2]),(port[0],port[2]))-math.dist((cur[1][0],cur[1][2]),(port[0],port[2]))
          cur=None; done=None
          if 'Find a Nether fortress' in a and not Q.TURNED.search(a): cur=(u,p,KIND(a),step(a),a)
        elif cur and done is None and re.match(r' native_\w+ [A-Z_]+',x): done=u; ends[(cur[2],cur[3],re.match(r' native_\w+ [A-Z_]+',x)[0])]+=1
tot=sum(tk.values()); print('total',tot)
for k,v in tk.most_common(22): print(k,'n',n[k],'ticks',v,round(v/tot,3),'mean',round(v/n[k],1),'med',S.median(lens[k]),'act',act[k],'gap',gap[k],'gap mean',round(gap[k]/n[k],1),'net out',round(gain[k]),'per1000',round(gain[k]/v*1000,1))
K=collections.Counter(); H=collections.Counter()
for k,v in tk.items(): K[k[0]]+=v; H[k[0]]+=gain[k]
print({k:(v,round(H[k]/v*1000,1)) for k,v in K.items()})
print(ends.most_common(30))
json.dump(dump,open(sys.argv[2],'w'))
D=dump
P=collections.defaultdict(list)
for d in D: P[tuple(d[:4])].append(d)
plus=minus=vert=path=0; st=[]; turns=0; back=0; ticks=0; leg=[]
for k,v in P.items():
  port=list(map(int,rows[k]['portal'].split())); h=None; t0=None; p0=None
  for d in v:
    a,b=d[6],d[7]; hor=math.dist((a[0],a[2]),(b[0],b[2])); o=math.dist((b[0],b[2]),(port[0],port[2]))-math.dist((a[0],a[2]),(port[0],port[2])); path+=math.dist(a,b); vert+=math.dist(a,b)-hor; ticks+=d[5]-d[4]
    if o>0: plus+=o
    else: minus-=o
    m=re.search(r'(?:Explore|Cut through|Make a way) (north|east|south|west)',d[10])
    if m and m[1]!=h:
      if h: turns+=1; st.append(d[4]-t0); leg.append(math.dist((p0[0],p0[2]),(a[0],a[2])))
      h=m[1]; t0=d[4]; p0=a
print('path',round(path),'outward',round(plus),'back',round(minus),'net',round(plus-minus),'lost to height',round(vert),'sideways',round(path-vert-plus-minus)); print('turns',turns,'per 1000',round(turns/ticks*1000,1),'ticks on a heading med',S.median(st),'blocks from turn to turn med',round(S.median(leg),1),'share under 16',round(sum(x<16 for x in leg)/len(leg),2),'mean',round(S.mean(leg),1))
c=collections.Counter(); 
for r in rows.values():
  for k in('dead_ends','no_headway','seen_out'): c[k]+=r[k]
print(c)
b=[d for d in D if d[8] in('Cut through','Make a way')]; T=sum(d[5]-d[4] for d in b)
for n,f in(('clear/dig',('clear','dig')),('bridge/pillar/stairs/fill',('bridge','pillar up','stairs up','fill')),('walking steps',('advance','walk on','walk','step down'))): print(n,sum(d[5]-d[4] for d in b if d[9] in f),round(sum(d[5]-d[4] for d in b if d[9] in f)/T,2))
print('digging',T,'steps clear+dig',sum(d[9] in('clear','dig') for d in b),'per tick',round(sum(d[9] in('clear','dig') for d in b)/T,4))
