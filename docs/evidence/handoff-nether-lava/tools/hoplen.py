import json,glob,math,collections
R=[]
for f in glob.glob('en30/*/**/*.jsonl',recursive=True):
    if f.startswith('en30/z/'): continue
    X=open(f).read().split('\n')
    try: fr=[json.loads(x) for x in X[1:] if x.startswith('{"tick"')]
    except Exception: continue
    for i,(a,b) in enumerate(zip(fr,fr[1:])):
        A,B=a['self'],b['self']
        if not(A['onGround'] and not B['onGround'] and .3<B['y']-A['y']<.5): continue
        d=a['decision']
        if not (d=='back from the edge' or 'away' in d or 'flee' in d or 'creeper' in d or 'back' in d): continue
        hit=False
        for c in fr[i:i+25]:
            hit|=any('hit-taken' in str(e) for e in c['events'])
            if c['tick']>a['tick'] and c['self']['y']<=A['y']+.01 and c['tick']>b['tick']:
                R.append((round(math.hypot(c['self']['x']-A['x'],c['self']['z']-A['z']),2),d,hit,c['tick']-a['tick'],f.split('/')[1],a['tick'])); break
c=collections.Counter(r[1] for r in R); print(c)
for d in c:
    v=sorted(r[0] for r in R if r[1]==d and not r[2]); 
    if v: print(d,len(v),'median',v[len(v)//2],'p90',v[int(.9*len(v))],'p97',v[int(.97*len(v))],'max',v[-5:])
print(sorted(r for r in R if not r[2])[-8:])
