import json,glob,re,os,sys
from ep import load
def con(b,s):
    for p in (f'{b}/{s}/*/console.txt',f'{b}/{s}/x/console.txt',f'zc17/{s}/x/console.txt' if b=='zc17r' else 'none'):
        g=glob.glob(p)
        if g: return g[0]
tot={}
for b in ('zc19',):
    nd=0; hit=[]; spell=0
    for s in '101 202 303 404 505 606 707 8675309 20261030 31102026'.split():
        c=con(b,s)
        if not c or not os.path.isdir(f'en30/{b}-{s}'): print('missing',b,s); continue
        L,tick=load(c)
        # deaths, with the player's world by its own portal lines (and a death puts it back in the Overworld)
        world={}; D=[]
        for i,l in enumerate(L):
            m=re.match(r'(\w+) steps through the portal from (\S+?):',l)
            if m: world[m[1]]='N' if m[2]=='overworld' else 'O'
            m=re.match(r'(\w+) died at ([-\d]+), ([-\d]+), ([-\d]+): (.*?) \(tick (\d+)',l)
            if m:
                D.append((m[1],int(m[6]),world.get(m[1],'O'),int(m[2]),int(m[3]),int(m[4]),m[5])); world[m[1]]='O'
        F={}
        for f in glob.glob(f'en30/{b}-{s}/**/*.jsonl',recursive=True):
            X=open(f).read().split('\n')
            try: h=json.loads(X[0]); fr=[json.loads(x) for x in X[1:] if x.startswith('{"tick"')]
            except Exception: continue
            if fr: F.setdefault(h['player'],[]).append(fr)
        for p,t,w,x,y,z,how in D:
            if w!='N': continue
            nd+=1; best=None
            for pl,ff in F.items():
                for fr in ff:
                    if not (t-700<fr[-1]['tick']<=t+2): continue
                    if abs(fr[-1]['self']['x']-x)>25 or abs(fr[-1]['self']['z']-z)>25: continue
                    for a,bb in zip(fr,fr[1:]):
                        A,B=a['self'],bb['self']
                        if 'back from the edge' in a['decision'] and A['onGround'] and not B['onGround'] and .3<B['y']-A['y']<.5 and not a['events'] and not bb['events']: best=max(best or (0,),(a['tick'],pl[:4],round(A['x'],2),round(A['y'],1),round(A['z'],2),a['seen'][0]['type'] if a['seen'] else '?',round(a['seen'][0]['distance'] or -1,1) if a['seen'] else 0,fr[-1]['tick'],round(fr[-1]['self']['y'],1)))
            if best:
                # the first word of lava after that hop
                hz=[tick(i) for i,l in enumerate(L) if l.startswith(p+' hazard spell') and best[0]-1<=tick(i)<=t and re.search('lava|alight',l)]
                hit.append((b,s,p,t,how[:45],'hop',best[0]-t,'at',best[2:5],best[5],best[6],'fight end',best[7]-t,best[8],'lava line after hop',hz[0]-best[0] if hz else None))
    print('##',b,'nether deaths',nd,'with a hop in the last 700',len(hit))
    for h in hit: print(*h)
