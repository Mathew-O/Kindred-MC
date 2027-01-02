import json,glob,re
# own hops while closing in (up 0.3-0.45 in a tick from the ground, health the same), and how far down each came
for b in ('zc18x','zc19x'):
    n=0; deep=[]
    for f in glob.glob(b+'/**/*.jsonl',recursive=True):
        L=open(f,errors='replace').read().split('\n')
        try: h=json.loads(L[0])
        except: continue
        fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        for i in range(1,len(fr)):
            a,c=fr[i-1],fr[i]; s,t=a['self'],c['self']
            if not(s['onGround'] and not t['onGround'] and 0.3<t['y']-s['y']<0.45 and s['health']<=t['health'] and a['decision'].startswith('close in')): continue
            if any('hit-taken' in str(v) for v in a['events']+c['events']): continue
            n+=1; low=s['y']; land=None
            for r in fr[i:i+60]:
                low=min(low,r['self']['y'])
                if r['self']['onGround']: land=r['self']; break
            if low<s['y']-3.5: deep.append((f.split('/')[1],h['player'],c['tick'],[round(s[k],1) for k in 'xyz'],round(s['y']-low,1),'landed' if land else 'not in frames',h['outcome'],a['seen'][0]['type'] if a['seen'] else ''))
    print(b,'own hops closing in',n,'came down over 3.5 lower',len(deep)); [print('  ',d) for d in sorted(deep)]
