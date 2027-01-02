# every hop made while the fight last said "back from the edge": from the ground, no blow, up 0.42; and what came of it
import json,glob,sys,os
def scan(root):
    out=[]
    for f in glob.glob(root+'/**/*.jsonl',recursive=True):
        L=open(f).read().split('\n')
        try: h=json.loads(L[0]); fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        except Exception: continue
        for a,b in zip(fr,fr[1:]):
            if a['decision']=='back from the edge' and a['self']['onGround'] and not b['self']['onGround'] and 0.3<b['self']['y']-a['self']['y']<0.5 and not any('hit' in str(e) for e in a['events']+b['events']):
                out.append((h['player'][:4],a['tick'],round(a['self']['x'],2),round(a['self']['y'],1),round(a['self']['z'],2),a['seen'][0]['type'] if a['seen'] else '?',round((a['seen'][0]['distance'] or -1),1) if a['seen'] else 0,fr[-1]['tick'],round(fr[-1]['self']['y'],1),round(fr[-1]['self']['health'],1),b['decision']))
    return sorted(out,key=lambda r:r[1])
for s in sys.argv[1:]:
    r=scan(s); print('==',s,len(r))
    for x in r: print(*x)
