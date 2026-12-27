import json,collections
C=json.load(open('/tmp/claude-0/s/138339408138/scratchpad/hg/climbs.json'))
sp=lambda c,n=10**9:sum(m*(b-1)/b for b,m in c['steps'][:n])
mi=lambda c:sum(m for b,m in c['steps'])
top=lambda c:max(c['lab'],key=c['lab'].get)
def why(c):
    if not c['mk']: return None
    return max(c['mk'],key=lambda x:x[1])[0]
def out(c):
    if c['back']>=8: return 'turns (F-25c6k33)'
    if top(c).endswith('logs'):
        k=why(c)
        if k and 'crafting table' in k[0]: return 'logs for a table (F-25c4gz)'
        if k and k[1]=='shield': return "logs for the shield (F-25c4gy)"
    return None
def line(n,L,key='bag'):
    K=[c for c in L if c[key]]
    s=sum(sp(c,min(len(c['steps']),c[key][2])) for c in K)
    print('%-34s climbs %4d steps %4d digging %6.1f most %6.1f | bag known %3d (most there %6.1f) SPARED %6.1f'%(n,len(L),sum(len(c['steps']) for c in L),sum(map(mi,L)),sum(map(sp,L)),len(K),sum(map(sp,K)),s));return s
for key in('bag','bagw'):
    print('== bag within',1200 if key=='bag' else 6000);line('all climbs by hand',C,key)
    G=collections.defaultdict(list)
    for c in C: G[out(c)].append(c)
    for g,L in G.items(): line(g or 'LEFT',L,key)
    line('left, all "for logs" out too',[c for c in G[None] if not top(c).endswith('logs')],key)
L=[c for c in C if not out(c)]
print('LEFT by purpose:')
P=collections.defaultdict(list)
for c in L: P[top(c)+(' / '+' '.join(why(c)) if why(c) else '')].append(c)
for p,X in sorted(P.items(),key=lambda x:-sum(map(sp,x[1])))[:18]: line(p[:34],X)
K=[c for c in L if c['bag']]
print('left: died on it',sum(c['died'] for c in L),'of',len(L),'climbs; digging minutes in climbs meeting a stuck spell %.1f of %.1f'%(sum(mi(c) for c in L if c['stuck']),sum(map(mi,L))))
print('bags (known, left):',sorted(c['bag'][2] for c in K)[:60]);print('zero bags',sum(c['bag'][2]==0 for c in K),'enough',sum(c['bag'][2]>=len(c['steps']) for c in K),'of',len(K),collections.Counter(c['bag'][1] for c in K))
print('--- checks')
print('how the left climbs end',collections.Counter(c['how'] for c in L),'all',collections.Counter(c['how'] for c in C))
import glob
dt={}
for f in glob.glob('/tmp/claude-0/s/138339408138/scratchpad/hg/[AB]/*/*/eval-result.json'):
    a,s=f.split('/')[-4:-2]
    for w,p in json.load(open(f))['players'].items(): dt[a,s,w]=[d['tick'] for d in p['deaths']]
for win in(100,600,1200): print('death within',win,'after its last climb line: left',sum(any(c['b']<=x<=c['e']+win for x in dt[c['a'],c['s'],c['w']]) for c in L),'all',sum(any(c['b']<=x<=c['e']+win for x in dt[c['a'],c['s'],c['w']]) for c in C))
Z=[c for c in L if c['bagw']];print('wide: zero',sum(c['bagw'][2]==0 for c in Z),'enough',sum(c['bagw'][2]>=len(c['steps']) for c in Z),'of',len(Z))
big=sorted(L,key=sp,reverse=True);print('ten dearest left hold %.1f of %.1f; bag known for %d'%(sum(map(sp,big[:10])),sum(map(sp,L)),sum(bool(c['bag']) for c in big[:10])))
