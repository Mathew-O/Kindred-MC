import json,glob,math
D=[]
for b in ('zc18x','zc19x'):
    for f in glob.glob(b+'/**/*.jsonl',recursive=True):
        fr=[json.loads(l) for l in open(f,errors='replace') if l.startswith('{"tick"')]
        for i in range(1,len(fr)):
            a,c=fr[i-1],fr[i]; s,t=a['self'],c['self']
            if not(s['onGround'] and not t['onGround'] and .3<t['y']-s['y']<.45 and a['decision'].startswith('close in')): continue
            hit=False
            for r in fr[i:i+40]:
                hit|=any('hit-taken' in str(v) for v in r['events'])
                if r['self']['onGround']:
                    if not hit and r['self']['y']>s['y']-1.2: D.append(math.hypot(r['self']['x']-s['x'],r['self']['z']-s['z']))
                    break
D.sort(); n=len(D); print(n,[round(D[int(n*q)],2) for q in (.5,.9,.95,.97,.99)],round(D[-1],2))
