"""F-25c4ea2: raw meals per hour played hungry, and deaths soon after one. usage: rate.py BATCH..."""
import json,re,glob,sys,bisect,collections
src=open('raw2.py').read().split('meals, check, drops')[0]; exec(src)
d=json.load(open('dump.json'))
for b in sys.argv[1:]:
  K=[m for m in d['could'] if m['batch']==b and m['where']=='overworld' and m['quiet']]; A=[m for m in d['all'] if m['batch']==b and m['item'] in RAW]; AO=[m for m in A if m['where']=='overworld']
  hung=collections.Counter(); known=collections.Counter(); D=[]; end=0
  for f in glob.glob(f'{b}/*/*/console.txt'):
    s=f.split('/')[-2]; L,tick=lines(f)
    for p in NAMES:
      R=[tuple(x) for x in d['reads']['|'.join((b,s,p))]]; W=d['world']['|'.join((b,s,p))]
      for (t,v),(u,_) in zip(R,R[1:]):
        w=W[bisect.bisect([x[0] for x in W],t)-1][1]
        for cap in(1200,6000):
          known[cap,w]+=min(u-t,cap)
          if v<=14: hung[cap,w]+=min(u-t,cap)
      end+=R[-1][0]-R[0][0]
      deaths=[(tick(i),l) for i,l in enumerate(L) if re.match(p+r' died at ',l)]; prev=0
      for t,l in deaths:
        h=re.search(r'hunger (\d+)',l); h=int(h[1]) if h else None
        ms=[m for m in K if m['seed']==s and m['player']==p and max(prev,t-6000)<=m['tick']<t]; D.append((s,p,t,h,len(ms),l[:150])); prev=t
  h=lambda x:x/72000
  print(b,'its kind',len(K),'raw all',len(A),'raw Overworld',len(AO),'| hours told',*('%d: %.1f, hungry %.2f (Overworld %.2f)'%(c,h(sum(v for k,v in known.items() if k[0]==c)),h(sum(v for k,v in hung.items() if k[0]==c)),h(hung[c,'overworld'])) for c in(1200,6000)))
  for c in(1200,6000): print('   cap',c,'per hungry Overworld hour: its kind %.1f, all raw %.1f; share hungry of told time %.2f'%(len(K)/h(hung[c,'overworld']),len(AO)/h(hung[c,'overworld']),hung[c,'overworld']/known[c,'overworld']))
  X=[x for x in D if x[4]]; print('   deaths',len(D),'with one in the 6,000 before',len(X),'food then 14 or less',sum(x[3] is not None and x[3]<=14 for x in X),'6 or less',sum(x[3] is not None and x[3]<=6 for x in X))
  if b=='c21': [print('     ',*x) for x in X]
