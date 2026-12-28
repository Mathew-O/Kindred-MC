import sys,re,json,glob,collections,math
sys.argv=['x','.']; sys.path.insert(0,'.')
from tl import load
from cube import SEEDS,PL
DIR=dict(north=(0,-1),south=(0,1),east=(1,0),west=(-1,0))
LOOK=re.compile(r'(Explore|Cut through|Tunnel|Make a way) (north|south|east|west) (?:for|toward) (animals|water|logs|wood|food|trees|a tree)')
F=re.compile(r'(?:fight back|outmatched) - (Back off from|Take cover from|Run from|Fight|Close in on) (\w+)( the way it came)?')
U=[];rows=[];C=collections.Counter()
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    L,tick=load('d',b,s); names={x['uuid']:x['name'] for x in json.load(open(f'../a/{b}/{s}/{s}/usercache.json'))}; fr={p:[] for p in PL}; end={p:[] for p in PL}
    for f in glob.glob(f'../enc/{b}/{s}/*/*.jsonl'):
      p=names[f.split('/')[-2]]; q=[json.loads(l) for l in open(f) if l.strip()]
      for j in q[1:]: fr[p].append((j['tick'],j['self'],[x for x in j['seen'] if x['afterMe']]))
      if len(q)>1: end[p].append((q[-1]['tick'],q[0].get('outcome','')))
    for p in PL:
      fr[p].sort(key=lambda x:x[0]); G=[];H=[];X=[];hurt=[]
      for i,l in enumerate(L):
        if not re.match(r'(?:F-\w+: )?'+p+r'\b',l): continue
        g=re.search(r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g: G.append((tick(i),(int(g[1]),int(g[2]),int(g[3])),g[4])); continue
        m=re.search(r' died at .*\(tick (\d+)',l)
        if m: X.append((int(m[1]),re.sub(r'^.*?: ','',l)[:60])); continue
        if re.search(' hurt fast|first hurt by',l) and re.search(r'by (?:a |an )?[a-z_]*(zombie|skeleton|creeper|spider|piglin|cube|slime|witch|enderman|pillager|drowned|husk|stray|hoglin|blaze|ghast|silverfish|vindicator)',l): hurt.append(tick(i))
        h=re.search(r'health ([\d.]+)',l)
        if h: H.append((tick(i),float(h[1])))
      H+= [(t,a['health']) for t,a,_ in fr[p]]; H.sort()
      for k in range(1,len(G)):
        t,pos,g=G[k]; lk=LOOK.search(g)
        if not lk: continue
        # the first look after the last fight or back-off
        n=k-1
        while n>=0 and not F.search(G[n][2]) and not LOOK.search(G[n][2]) and t-G[n][0]<=200: n-=1
        if n<0 or t-G[n][0]>200 or not F.search(G[n][2]): continue
        m=F.search(G[n][2]); mob=m[2]; C['looks just after']+=1
        done=[o for e,o in end[p] if G[n][0]-5<=e<=t+5]
        if m[1]=='Fight' and done and 'defeated' in done[-1]: C['the mob dead or gone']+=1; continue
        # where the mob was
        w=None;src=None
        for ft,me,seen in reversed([x for x in fr[p] if t-200<=x[0]<=t]):
          z=[x for x in seen if x['type']==mob and x.get('dx') is not None]
          if z: a=min(z,key=lambda x:x['distance']); w=(me['x']+a['dx']-pos[0]-.5,me['z']+a['dz']-pos[2]-.5); src='frame'; break
        if w is None:
          # straight back-offs: the mob lay the other way
          r=n
          while r>=0 and t-G[r][0]<=200:
            q=F.search(G[r][2])
            if q and q[1] in('Back off from','Run from') and not q[3]:
              e=G[r+1][1]; d=(e[0]-G[r][1][0],e[2]-G[r][1][2])
              if math.hypot(*d)>=2: w=(G[r][1][0]-pos[0]-d[0]/math.hypot(*d)*5,G[r][1][2]-pos[2]-d[1]/math.hypot(*d)*5); src='back-off'; break
            r-=1
        if w is None or math.hypot(*w)<.5: C['the mob\'s place not known']+=1; U+=[(b,s,p,t,lk[2],mob,x) for x in X if t<=x[0]<=t+400]; continue
        v=DIR[lk[2]]; ang=math.degrees(math.acos(max(-1,min(1,(v[0]*w[0]+v[1]*w[1])/math.hypot(*w)))))
        h0=[h for q,h in H if q<=t]; h0=h0[-1] if h0 else None; later=[h for q,h in H if t<q<=t+200]
        hit=any(t<q<=t+200 for q in hurt) or h0 is not None and any(h<=h0-1 for h in later)
        dead=[x for x in X if t<=x[0]<=t+400]
        hit=hit or any(t<=x[0]<=t+200 and re.search('slain|shot|blown|doomed',x[1]) for x in X)
        rows.append(dict(g=(b,s,p),t=t,mob=mob,ang=ang,src=src,what=lk[3],h=h0,hit=hit,dead=dead[0] if dead else None,off=math.hypot(*w),dirn=lk[2],errand='hurt and out of food' in g))
print(dict(C),'judged',len(rows),collections.Counter(r['src'] for r in rows),collections.Counter(r['what'] for r in rows))
def tab(R,n):
  for nm,S in(('toward (45 or less)',[r for r in R if r['ang']<=45]),('other',[r for r in R if r['ang']>45])):
    lives={(r['g'],r['dead'][0]) for r in S if r['dead']}
    print(f"  {n} {nm}: {len(S)} of {len(R)} ({100*len(S)/max(1,len(R)):.0f}%), hit in 200 {sum(r['hit'] for r in S)} ({100*sum(r['hit'] for r in S)/max(1,len(S)):.0f}%), dead in 400: looks {sum(bool(r['dead']) for r in S)}, lives {len(lives)} ({100*len(lives)/max(1,len(S)):.1f} a hundred looks)")
tab(rows,'all'); tab([r for r in rows if r['src']=='frame'],'by a frame'); tab([r for r in rows if r['src']!='frame'],'by the back-off'); tab([r for r in rows if r['h'] is not None and r['h']<10],'under 10 health'); tab([r for r in rows if r['errand']],'the hungry errand')
last={}
for r in rows:
  if r['dead']: last[r['g'],r['dead'][0]]=r
print('lives by the LAST look before it: toward',sum(r['ang']<=45 for r in last.values()),'other',sum(r['ang']>45 for r in last.values()))
for (g,T),r in sorted(last.items()): print(*g,T,r['dead'][1][:45],'| look',r['dirn'],r['what'],T-r['t'],'before, angle',round(r['ang']),r['src'],'mob',r['mob'],round(r['off'],1),'off, health',r['h'])

print('deaths in 400 of a look with the mob\'s place not known',len(U)); [print('  ',*u[:6],u[6][0]-u[3],u[6][1][:50]) for u in U]
print('health read within 200 after, known for',sum(1 for r in rows if r['hit'] is not None))
