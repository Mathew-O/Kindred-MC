import json,glob,sys
# f18.py SEED x z tfrom tto : frames of any fight with a self position near x,z in the ticks
def fights(seed):
    for f in glob.glob(f'zc19x/{seed}/**/*.jsonl',recursive=True):
        L=open(f).read().split('\n'); h=json.loads(L[0]); fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        yield f,h,fr
seed,x,z,a,b=sys.argv[1],float(sys.argv[2]),float(sys.argv[3]),int(sys.argv[4]),int(sys.argv[5])
R=[]
for f,h,fr in fights(seed):
    fr=[r for r in fr if a<=r['tick']<=b and abs(r['self']['x']-x)<25 and abs(r['self']['z']-z)<25]
    if fr: R.append((fr[0]['tick'],h['outcome'],h['player'][:4],fr))
R.sort(key=lambda r:r[0])
for t,o,p,fr in R:
    print(f'--- {p} {t} {len(fr)} {o}'); last=None
    for r in fr:
        s=r['self']; e=r['seen'][:2]
        k=(s['onGround'],r['decision'],s['health'])
        if k==last and r['tick']%5: continue
        last=k
        print(r['tick'],'%.2f %.2f %.2f'%(s['x'],s['y'],s['z']),'hp',round(s['health'],1),'G' if s['onGround'] else 'air','bl' if s['blocking'] else '', [(m['type'][:8],round(m['distance'] or -1,1),round(m.get('dy') or 0,1),'v' if m['visible'] else '-') for m in e],r['decision'][:80],[str(v)[:90] for v in r['events']])
