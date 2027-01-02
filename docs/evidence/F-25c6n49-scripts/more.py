import json,re,glob,bisect,collections,os
C=collections.Counter; S=[o for o in json.load(open('spells.json')) if o['what']!='had one after all']; LEFT=json.load(open('left.json')); D={'c18':'../a/c18','c19':'../a/c19','c20':'../t20','c21':'../t21'}
bad=[o for o in S if o['what']=='died' or o['still'][0]>=12000]; W=C();N=C(); cache={}
def load(b,s):
    if (b,s) in cache: return cache[b,s]
    L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l.rstrip('\n')) for l in open(f'{D[b]}/{s}/{s}/console.txt',errors='replace')];at=[];tk=[]
    for i,l in enumerate(L):
        m=re.search(r'asked again at tick (\d+)',l) or re.search(r' died at .*\(tick (\d+)',l)
        if m and (not tk or int(m[1])>=tk[-1]): at.append(i);tk.append(int(m[1]))
    def tick(i):
        k=bisect.bisect(at,i); return tk[0] if k==0 else tk[-1] if k==len(at) else int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
    cache.clear(); cache[b,s]={p:[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b%s\b'%p,l[:70])] for p in('Kindred','Sol','Echo')}; return cache[b,s]
print('# deaths a Nether hour, with a pickaxe and without')
for b in D:
  for s in sorted(os.listdir(D[b])):
    if not os.path.exists(f'{D[b]}/{s}/{s}/console.txt'): continue
    for p,own in load(b,s).items():
      w='o';t0=0; Z=sorted([(o['t'],o['end'],o['still'][0]) for o in S if (o['b'],o['s'],o['p'])==(b,s,p)])
      def add(a,z,dead):
        no=sum(max(0,min(z,e)-max(a,q))-(st if st>=12000 else 0) for q,e,st in Z if e>a and q<z); no=max(0,no); full=sum(max(0,min(z,e)-max(a,q)) for q,e,_ in Z if e>a and q<z)
        N['without']+=no; N['with']+=z-a-full
        if dead: W['without' if any(q<=z<=e+5 for q,e,_ in Z) else 'with']+=1
      for t,l in own:
        m=re.match(p+r' steps through the portal from (\w+)',l)
        if m:
          if m[1]=='overworld': w='n';t0=t
          elif w=='n': add(t0,t,0); w='o'
        elif re.match(p+r' died at ',l):
          if w=='n': add(t0,t,1)
          w='o'
      if w=='n': add(t0,own[-1][0],0)
for k in('with','without'): print(k,'%.1f hours'%(N[k]/72000),W[k],'deaths','%.1f an hour'%(W[k]/(N[k]/72000)))
print('# where the table or wood went')
for o in bad:
  c=o['cross'] or {}
  if not (c.get('table') or (c.get('pl') or 0)>=4 or c.get('lo')): continue
  own=load(o['b'],o['s'])[o['p']]; print('--',o['b'],o['s'],o['p'],'crossed',c['t'],'table',c['table'],'pl',c['pl'],'lo',c['lo'],'without from',o['t'],o['what'])
  z=[(t,l) for t,l in own if c['t']-20<=t<=o['t']+20 and re.search(r'crafting.table|native_craft COMPLETED|_planks|_log|_stem|died at',l) and not re.search('goal at|swap|memory|remember|torch|digs \(diag',l)]
  for t,l in z[-9:]: print('    ',t,l[:125])
print('# broken and left')
R=C()
for b,s,p,t,pos,w in LEFT:
  own=load(b,s)[p]; n=[l for T,l in own if t-20<=T<=t+1200]; said=next((l for l in n if 'crafting_table' in l and re.search('leaves|sets aside|lying',l)),''); lab=[re.sub(r'.*goal at [-0-9 ]+: ','',l) for l in n if ' goal at ' in l]; tries=sum('rafting table' in x and 'ick up' in x for x in lab)
  why='says it leaves it: '+re.sub(r'-?\d+(\.\d+)?','N',said.split(' lying at')[-1])[:0]+(re.search(r'(blocked true \([^:;)]*|blocked false[^:]{0,40}|no slot free[^;:]*|sets aside[^:]*)',said) or [''])[0] if said else 'nothing said'
  nxt=next((x for x in lab if 'rafting' not in x),''); R[w,re.sub(r'-?\d+','N',why)[:60],'asked' if tries else 'not asked']+=1
  if b=='c21' or (w=='n'): print(b,s,p,t,w,why[:70],'asked',tries,'| next:',nxt[:80])
for k,v in R.most_common(): print(v,*k)
