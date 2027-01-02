# the recorded hops away from a hissing creeper: where a kept moment of the same game holds the ground there, would hopLandsSafe refuse, and would the player stand?
import json,glob,math,re,os,sys
ROOT={'za16':'zruns/a16','zb16':'zruns/b16','zc17r':'zruns/c17','zc18':'zc18'}
def reps(b,s):
    out=[]
    for f in glob.glob(f'{ROOT[b]}/{s}/**/replay.json',recursive=True)+glob.glob(f'{ROOT[b]}/{s}/replays/**/replay.json',recursive=True):
        j=json.load(open(f)); out.append((j['tick'],j['dimension'],j['origin'],j['size'],f[:-4]+'snbt'))
    return list({r[4]:r for r in out}.values())
H=[]
for f in glob.glob('en30/*/**/*.jsonl',recursive=True):
    if '/z/' in f: continue
    X=open(f).read().split('\n')
    try: fr=[json.loads(x) for x in X[1:] if x.startswith('{"tick"')]
    except Exception: continue
    for i,(a,b) in enumerate(zip(fr,fr[1:])):
        A,B=a['self'],b['self']
        if a['decision']=='run from the hissing creeper' and A['onGround'] and not B['onGround'] and .3<B['y']-A['y']<.5:
            low=None;d=None
            for c in fr[i+1:i+40]:
                if c['self']['onGround']: low=c['self']['y']-A['y']; d=(c['self']['x']-A['x'],c['self']['z']-A['z']); break
            H.append((f.split('/')[1],a['tick'],A['x'],A['y'],A['z'],low,d,(B['x']-A['x'],B['z']-A['z']),a['seen'][0]))
print('hops',len(H)); 
import collections
print('height it came down at, against where it left:',collections.Counter(None if h[5] is None else round(h[5]) for h in H))
R={}
n=0;res=[]
for h in H:
    b,s=h[0].split('-'); 
    if (b,s) not in R: R[b,s]=reps(b,s)
    best=None
    for t,dim,o,sz,f in R[b,s]:
        if all(o[k]+m<=h[2+k]<o[k]+sz[k]-m for k,m in((0,5),(1,5 if False else 4),(2,5))):
            if best is None or abs(t-h[1])<abs(best[0]-h[1]): best=(t,dim,o,sz,f)
    if best: n+=1; res.append((h,best))
print('with ground kept',n, 'within 2000 ticks',sum(abs(b[0]-h[1])<2000 for h,b in res))
import pickle; pickle.dump(res,open('crhop.pkl','wb'))
