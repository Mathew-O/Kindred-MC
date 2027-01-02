import json,glob,re,sys
from ep import load
Q='''c20 101 Echo 239235;c20 505 Kindred 110887;c20 606 Sol 131766;c21 20261030 Kindred 86171;c21 20261030 Sol 120882;c21 20261030 Kindred 221089;c21 20261030 Echo 221233;c21 303 Echo 122280;c21 404 Sol 48098;c21 404 Echo 92262;c21 404 Kindred 219646'''.split(';')
def ids(b,s,L):
    pass
def recs(b,s):
    R=[]
    for f in glob.glob(f'z{b}x/{s}/**/*.jsonl',recursive=True):
        A=open(f,errors='replace').read().split('\n')
        try:h=json.loads(A[0])
        except: continue
        fr=[json.loads(l) for l in A[1:] if l.startswith('{"tick"')]
        if fr: R.append((h,fr))
    return R
if __name__=='__main__':
  W=int(sys.argv[1]) if len(sys.argv)>1 else 900
  for q in Q:
    b,s,p,T=q.split(); T=int(T); print('=====',q)
    R=recs(b,s); C=load(glob.glob(f'z{b}/{s}/*/console.txt')[0]); L,tick=C
    # player's id: folder whose recordings end nearest; match by console 'fight starts' health
    d=glob.glob(f'z{b}/{s}/*/replays/world/{p}-{T}/replay.json')
    o=json.load(open(d[0])) if d else None
    hits=[r for r in R if T-W<=r[1][-1]['tick']<=T+5]
    ev=[]
    for h,fr in hits:
        if not any(m['type']=='magma_cube' for r in fr for m in r['seen']): continue
        a=fr[0]; pos=(round(a['self']['x']),round(a['self']['y']),round(a['self']['z']))
        cs=[(m['distance'],m['visible'],m['believedHealth'],m['afterMe']) for m in a['seen'] if m['type']=='magma_cube']
        took=[(r['tick']-T,[e for e in r['events'] if 'hit-taken' in e]) for r in fr if any('hit-taken' in e for e in r['events'])]
        ev.append((a['tick'],f"  rec {h['player'][:4]} {a['tick']-T}..{fr[-1]['tick']-T} at {pos} hp {a['self']['health']:.1f}->{fr[-1]['self']['health']:.1f} cubes {[(round(c[0],1),'v' if c[1] else '-',c[2]) for c in cs][:4]} took {[(t,re.sub(r'hit-taken ?','',x[0])[:40]) for t,x in took]}"))
    for i,l in enumerate(L):
        t=tick(i)
        if T-W<=t<=T and re.search(r'\b'+p+r'\b',l[:60]) and re.search('magma.cube',l) and not re.search('fight (starts|ends)|goal at|native_|hurt fast',l): ev.append((t,f'  {t-T} {l[:230]}'))
        m=re.match(p+r' (?:hurt fast: (.*?); health ([\d.]+)|fight (?:starts|ends) .*?health ([\d.]+))',l)
        if m and T-W<=t<=T: ev.append((t,f"  {t-T} {'HURT '+m[1]+' hp '+m[2] if m[1] else 'hp '+m[3]} | {re.search(r'mobs within 8 ([^;]*)',l)[1] if 'mobs within 8' in l else ''}"))
    for t,x in sorted(ev,key=lambda e:e[0]): print(x)
