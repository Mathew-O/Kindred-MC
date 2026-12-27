import re,sys,collections
from cr import read,SEEDS
FOOD=r'picked up (\d+) minecraft:(beef|porkchop|mutton|chicken|rabbit|cod|salmon|cooked_\w+|apple|bread|sweet_berries|carrot|potato)\b'
S=collections.Counter()
for a in sys.argv[1:]:
  rows=[]
  for s in SEEDS:
    L,tick,X,H=read(a,s)
    T=[tick(i) for i in range(0,len(L),50)]
    import bisect
    for k,h in enumerate(H):
      if not h['end'].startswith('let through'): continue
      p=h['p']; t0=h['t1']-h['ticks']; i0=max(0,bisect.bisect_left(T,t0)*50-60)
      nx=[x['i'] for x in X if x['p']==p and x['i']>h['i1']][:1]; nh=[g['i0'] for g in H if g['p']==p and g['i0']>h['i1']][:1]
      after=min(nx+nh+[len(L)-1])
      ff=collections.Counter();got=collections.Counter();foods=[];hp=[];eat=[];hurt=0;own=[];aft=collections.Counter();aown=[];died=0;night=0
      for i in range(i0,after+1):
        l=L[i]
        if p not in l[:30]: continue
        inh=i<=h['i1']
        m=re.match(p+r' food floor: \d+ of \d+ edible, (.*?) \(F',l)
        if m and inh: ff[re.sub(r'not offered \((.*?)[,(].*|not offered \((.*)\)?',lambda g:g[1] or g[2],m[1])[:28]]+=1
        m=re.search(FOOD,l)
        if m: (got if inh else aft)[m[2]]+=int(m[1])
        m=re.search(r'nothing to eat \(food (\d+)',l)
        if m and inh: foods.append(int(m[1]))
        if inh and ' hurt fast' in l: hurt+=1
        m=re.search(r'its one look for animals ended at .*?, .*?, .*?, (.*?);',l)
        if m: (own if inh else aown).append(m[1])
        if ' died at' in l and not inh: died+=1
      big=lambda e:'day' if '12000' in e else 'nothing gained' if 'nothing gained' in e else 'ate, then looked'
      r=dict(seed=s,p=p,t1=h['t1'],end=big(h['end']),ticks=h['ticks'],lit=h['lit'],idle=h['idle'],food0=foods[:1],mx=max(foods or [0]),fend=h['food'],held=ff['its crossing held for food '] or sum(v for k,v in ff.items() if k.startswith('its crossing')),got=dict(got),hurt=hurt,own=own,aown=aown,aft=dict(aft),died=died,ate=h['ate'])
      rows.append(r)
      print(a,s,p,h['t1'],r['end'],'|',h['ticks'],'lit',h['lit'],'|food',r['food0'],'max',r['mx'],'end',h['food'],'|heldlines',r['held'],'|got',r['got'],'|hurt',hurt,'|own in',own,'|own after',aown,'got after',r['aft'],'died' if died else '')
  c=collections.Counter()
  for r in rows:
    c['n']+=1; c[r['end']]+=1; c['ate in hold']+=r['ate']!='nothing'; c['bar 6 or less all the hold']+= 0<r['mx']<=6; c['hurt fast in it']+=r['hurt']>0
    c['own look done after, nothing got']+=bool(r['aown']) and not r['aft']; c['own look after']+=bool(r['aown']); c['own look in hold']+=bool(r['own']); c['food got after before crossing']+=bool(r['aft']); c['ticks']+=r['ticks'];c['lit']+=r['lit'];c['idle']+=r['idle']
    c['bar 18+ at end']+=r['fend']>=18
  print(a,dict(c))
