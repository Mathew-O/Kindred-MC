import json,glob,sys
for root in sys.argv[1:]:
    R=[]
    for f in glob.glob(root+'/**/*.jsonl',recursive=True):
        X=open(f).read().split('\n')
        try: h=json.loads(X[0]); fr=[json.loads(l) for l in X[1:] if l.startswith('{"tick"')]
        except Exception: continue
        if not fr or not(10<fr[0]['self']['x']<19 and -20<fr[0]['self']['z']<-11 and 64<fr[0]['self']['y']<71): continue
        s=fr[0]['seen']; n=sum(1 for a,b in zip(fr,fr[1:]) if a['decision']=='back from the edge' and a['self']['onGround'] and not b['self']['onGround'] and b['self']['y']-a['self']['y']>.3)
        w=sum(1 for a in fr if a['decision']=='back from the edge')
        R.append((fr[0]['tick'],h['player'][:4],s[0]['type'] if s else '?',round(s[0]['distance'] or -1) if s else 0,'frames',len(fr),'edge',w,'hops',n,'end',round(fr[-1]['self']['x'],2),round(fr[-1]['self']['z'],2),h['outcome'][:60],'fire',fr[-1]['self']['fireTicks']))
    print('==',root,len(R))
    for r in sorted(R): print(*r)
