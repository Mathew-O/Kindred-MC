import pickle,collections,re
from rule import *
ACT={}
A=pickle.load(open('all.p','rb')); X=spells(A,least=20,long=600,new=0)
def out(x): return min(12000,x['first'][0] if x['first'][0] is not None else 12000)
def c(x):
    w=any(WAY.search(k) for k in x['h'][7]); s=any('water' in k.lower() for k in x['h'][2]); g=any('fill #' in k or 'level lower' in k for k in x['h'][2])
    return 'gv' if g else 'own way back, no water' if w and not s else 'own way back, water step in it' if w else 'other, water step' if s else 'other'
T=collections.defaultdict(lambda:[0,0,0,0]);
for x in X:
    k=(x['who'][0],c(x)); T[k][0]+=1;T[k][1]+=alone(x);T[k][2]+=0 if alone(x) else out(x);T[k][3]+=sum(3600 for t,w in x['P']['mv'] if w=='dog' and x['t']-600<=t<=x['t']+out(x))
print('batch, kind: spells, out alone, minutes to out in the rest, official stuck minutes in it')
for k in sorted(T): print(*k,T[k][:2],round(T[k][2]/1200,1),round(T[k][3]/1200,1))
print('\nFALSE ALARMS')
for x in X:
    if alone(x): print(*x['who'],x['t'],'out',x['first'][0],x['first'][3],'|',' | '.join(f'{v}x {k[:60]}' for k,v in x['K'].items()))
print('\nC17/C18 rest, not own way back')
for x in X:
    if x['who'][0] in('c17','c18') and not alone(x) and c(x)!='own way back, no water': print(*x['who'],x['t'],'n',x['n'],'out',x['first'][0],x['first'][1],c(x),'|',' | '.join(f'{v}x {k[:60]}' for k,v in x['K'].items()))
# what a move elsewhere did in them: from its begin until out for good; and whether the same steps were at it again within 6,000 ticks
R=[]
for x in X:
    P=x['P']; e=x['t']+out(x)
    for t,w in P['mv']:
        if x['t']<=t<=e+1:
            again=[h for h in ACT.setdefault(x['who'],act(P,20,600,0)) if t+300<h[0]<=t+6000 and len(set(h[7])&set(x['h'][7]))>=2] if 'ACT' in globals() else []
            R.append((x['who'][0],w,e-t,bool(again))); break
    else:
        pass
print('\nfirst move in a spell: n',len(R),'out within 600',sum(r[2]<=600 for r in R),'1200',sum(r[2]<=1200 for r in R),'2400',sum(r[2]<=2400 for r in R))
# deaths within 1,200 of an early move in e40c18
d=[(b,s,p,t,min([u-t for u in P['die'] if 0<=u-t<=1200] or [None],key=lambda z:z if z is not None else 9e9)) for b,s,p,P in A if b=='c18' for t,w in P['mv'] if w=='fp']; print('early moves',len(d),'death within 1200',[y for y in d if y[4] is not None])
print('again within 6000 of the first move, by batch',collections.Counter((r[0],r[3]) for r in R),'out within 1200 and again',sum(1 for r in R if r[2]<=1200 and r[3]))
# where each step of the pair ends: the walk that ends in the same one or two cells
W=re.compile(r'way back|back the way|Back to|Head back|Walk to|Explore|to the wall|walk on|Look|Back to dry')
n=one=0; names=collections.Counter(); two=0
for x in X:
    if alone(x): continue
    G=[g for g in x['P']['g'] if x['h'][1]<=g[0]<=x['h'][0]]; ends=collections.defaultdict(collections.Counter)
    for g,h in zip(G,G[1:]): ends[g[2]][h[1]]+=1
    cand=[k for k in x['h'][7] if W.search(k) and not SAFE.search(k) and sum(c for _,c in ends[k].most_common(2))>=0.8*sum(ends[k].values())]
    n+=1; one+=len(cand)==1; two+=len(cand)>1; names[tuple(sorted(re.sub(r'^.*: ','',k)[:26] for k in cand))]+=1
print('spells',n,'one such walk',one,'two or more',two,'none',n-one-two); print(names.most_common(25))
