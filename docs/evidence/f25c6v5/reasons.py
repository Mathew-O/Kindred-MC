import sys,re,collections,statistics as st
R=[];L={};held=0
for q in 'ade':
    P=collections.defaultdict(list); last={}
    for l in open(f'{sys.argv[1]}/six-{q}.log',errors='replace'):
        if 'V5TRIAL' in l: print(q,re.search(r'V5TRIAL (.{0,90})',l)[1])
        if re.search(r' died at ',l): print('  DIED',l[60:200])
        i=l.find('V4|')
        if i<0: continue
        v=l[i:].rstrip('\n').split('|'); P[v[1],int(v[2])].append(v)
    for (n,t),p in P.items():
        f=[v for v in p if v[3]=='0']
        if not f: continue
        v=f[0]; m=re.match(r'memo age=(-?\d+)',v[8]); cell=(n,v[4],v[6])
        an=v[9]
        if an!='-': last[cell]=(t,an)
        elif cell in last and t-last[cell][0]<=120: an=last[cell][1]
        if len(p)>=3: L[q,n]=L.get((q,n),0)+1; continue
        R.append(dict(q=q,n=n,t=t,air=v[5],why=v[8],anew=an,ref=v[12] if len(v)>12 else '',edit=v[10],mk=v[11]))
print('real',len(R),'shut',sum(L.values()),'air',sum(r['air']=='true' for r in R)); print(collections.Counter((r['q'],r['n']) for r in R).most_common(9))
def kind(r):
    w=r['why']; m=re.match(r'(memo|kept) age=(-?\d+)',w)
    if m: return ('memo same tick' if int(m[2])<=0 else 'memo remembered') if m[1]=='memo' else 'kept plan'
    if w.startswith('planned'): return 'planned: '+re.sub(r'steps=0 .*','no step',re.sub(r'steps=[1-9]\d* whole=(\w+) edit=(-?\d+) .*wantsEdit=(\w+).*',lambda m:f"steps, whole={m[1]} walksonly={m[2]=='-1'} wantsEdit={m[3]}",w[8:]))
    return w or 'none'
def tell(S,t):
    print('\n==',t,len(S))
    for k,v in collections.Counter(map(kind,S)).most_common(): print(f'{v:4} {100*v/len(S):.0f}% {k}')
    for K in ('memo remembered','memo same tick','kept plan'):
        M=[r for r in S if kind(r)==K]
        if not M: continue
        A=[r for r in M if r['anew']!='-']; g=lambda k,r:re.search(k+r'=(-?[\w.]+)',r['anew'])[1]
        whole=[r for r in A if g('whole',r)=='true']; use=[r for r in whole if not(g('wantsEdit',r)=='true' and g('edit',r)=='-1')]
        off12=[r for r in A if int(g('off',r))>=12]
        us=[int(g('us',r))/1000 for r in A]; ages=[int(re.search(r'age=(-?\d+)',r['why'])[1]) for r in M]
        print(f'  {K}: {len(M)}, anew asked {len(A)}, whole {len(whole)}, whole+usable {len(use)}, off>=12 {len(off12)}, some step {sum(g("steps",r)!="0" for r in A)}; nearer median',A and st.median(float(g('nearer',r)) for r in A),'| ms median/max',us and (round(st.median(us),1),round(max(us),1),round(sum(us))),'| age median/max',st.median(ages),max(ages),'| wantsEdit',sum(g('wantsEdit',r)=='true' for r in A),'walks only',sum(g('edit',r)=='-1' and g('steps',r)!='0' for r in A),'blocks0',sum(g('blocks',r)=='0' for r in A))
    print('  tunnel:',collections.Counter(re.sub(r'-?\d+','N',r['ref'])[:60] for r in S).most_common(6))
tell(R,'all'); X=[r for r in R if (r['q'],r['n']) not in (('a','Vim'),('e','Vala'))]; tell(X,'two named left out')
top=[k for k,_ in collections.Counter((r['q'],r['n']) for r in R).most_common(2)]; tell([r for r in R if (r['q'],r['n']) not in top],'top two of this play out '+str(top))
import random
for r in X[:8]: print(r)
print('\n#### BLOCKS')
def f(r,k):
    m=re.search(k+r'=(-?\w+)',r['anew']+' '+r['why']); return int(m[1]) if m else None
S=[r for r in X if r['air']!='true']
print('ground turns',len(S),'no block',sum(f(r,'blocks')==0 for r in S))
for r in S:
    pass
print(collections.Counter((r['n'],r['q'],'0' if f(r,'blocks')==0 else '1-7' if f(r,'blocks')<8 else '8+') for r in S))
print('nodes 0blk',sorted(f(r,'nodes') for r in S if f(r,'blocks')==0)[::8]); print('nodes blk',sorted(f(r,'nodes') for r in S if f(r,'blocks')))
print(collections.Counter(('0' if f(r,'blocks')==0 else '+',re.sub(r'-?\d+|NORTH|SOUTH|EAST|WEST','',r['ref'])[:40]) for r in S))
print(collections.Counter((r['q'],r['n'],re.search(r'cell=([^a-z]*)',r['why'])[1] if 'cell=' in r['why'] else '?') for r in S).most_common(20))
