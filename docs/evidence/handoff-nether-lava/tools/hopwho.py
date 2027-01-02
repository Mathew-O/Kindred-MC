import json,glob,sys,collections
for root in sys.argv[1:]:
    for f in glob.glob(root+'/**/*.jsonl',recursive=True):
        X=open(f).read().split('\n'); fr=[json.loads(x) for x in X[1:] if x.startswith('{"tick"')]
        if not fr or not fr[0]['seen']: continue
        c=collections.Counter()
        for a,b in zip(fr,fr[1:]):
            if a['self']['onGround'] and not b['self']['onGround'] and .3<b['self']['y']-a['self']['y']<.5: c[a['decision']]+=1
        z=max(r['self']['z'] for r in fr); x=min(r['self']['x'] for r in fr)
        print(root.split('/')[3],fr[0]['tick'],fr[0]['seen'][0]['type'],len(fr),dict(c),'maxz',round(z%16,2),'minx',round(x%16,2),json.loads(X[0])['outcome'][:50])
