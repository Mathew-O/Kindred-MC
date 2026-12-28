import json,glob,re,collections
deaths={}
for b in ('zc18','zc19'):
    for f in glob.glob(b+'/*/*/replays/world/*/replay.json'):
        d=json.load(open(f))
        if d['kind']=='death' and 'nether' in d['dimension']: deaths.setdefault((b,f.split('/')[1]),[]).append((d['tick'],d['player'],d['cause']))
R=[]
for b in ('zc18','zc19'):
    for f in glob.glob(b+'x/**/*.jsonl',recursive=True):
        L=open(f,errors='replace').read().split('\n')
        try:h=json.loads(L[0])
        except:continue
        fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        if not fr: continue
        s0=fr[0]['seen']
        if not s0 or s0[0]['type']!='piglin': continue
        s=f.split('/')[1]; t0=fr[0]['tick'];t1=fr[-1]['tick']
        dist=s0[0]['distance'] or 99
        hits=sum('hit-landed' in str(v) for r in fr for v in r['events']); took=[r['tick']-t0 for r in fr for v in r['events'] if 'hit-taken' in str(v)]
        pl={}
        R.append((b,s,h['player'],t0,t1,round(dist,1),s0[0].get('afterMe'),round(fr[0]['self']['health'],1),round(fr[-1]['self']['health'],1),hits,len(took),took[0] if took else None,h['outcome'],max(len([m for m in r['seen'] if m['type'].startswith('pigl') or m['type']=='hoglin']) for r in fr),[fr[0]['self'][k] for k in 'xyz']))
# one approach = fights of one player less than 600 ticks apart
R.sort(key=lambda r:(r[0],r[1],r[2],r[3])); E=[]
for r in R:
    if E and E[-1][0][:3]==r[:3] and r[3]-E[-1][-1][4]<600: E[-1].append(r)
    else: E.append([r])
names={}
def died(e):
    b,s=e[0][:2]
    for t,p,c in deaths.get((b,s),[]):
        if e[-1][4]-5<=t<=e[-1][4]+600: 
            return (t,p,c)
T=collections.defaultdict(lambda:[0,0,0])
for e in E:
    d=e[0][5]; k=('after it' if e[0][6] else 'not after it','<4' if d<4 else '4-8' if d<8 else '8+'); x=died(e); T[k][0]+=1; T[k][1]+=bool(x); T[k][2]+=any(r[9] for r in e)
print('approaches',len(E)); [print(k,'n, death within 600 of the last fight, landed a hit:',v) for k,v in sorted(T.items())]
for e in E:
    x=died(e)
    if x: print(e[0][:2],e[0][3],'dist',e[0][5],'after',e[0][6],'hp',e[0][7],'fights',len(e),'most seen',max(r[13] for r in e),x)
