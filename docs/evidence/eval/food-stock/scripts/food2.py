from food import *
import statistics as S
from math import comb
# --- robustness
print('=U'); 
def rate(X): h=sum(g[1] for g in X)/72000;d=sum(g[2] for g in X);return d,h,d/h if h else 0
for nm,X in(('below',G),('nether',NT)):
    for f in(True,False): print(nm,'first' if f else 'later','empty',['%.2f'%q for q in rate([g for g in X if g[0]==0 and g[3]==f])],'some',['%.2f'%q for q in rate([g for g in X if g[0]>0 and g[3]==f])],'24+',['%.2f'%q for q in rate([g for g in X if g[0]>=3 and g[3]==f])])
    # labels shuffled within game and life kind: how often is empty-minus-some this large, by deaths expected from hours
    R=random.Random(1);cells=collections.defaultdict(list)
    for g in X: cells[g[4],g[3]].append(g)
    def stat(lab):
        hE=dE=hS=dS=0
        for c in cells:
            for g,e in zip(cells[c],lab[c]):
                if e: hE+=g[1];dE+=g[2]
                else: hS+=g[1];dS+=g[2]
        return (dE/hE)/(dS/hS) if hE and hS and dS else 9
    lab={c:[g[0]==0 for g in cells[c]] for c in cells};o=stat(lab);n=0
    for _ in range(4000):
        for c in lab: R.shuffle(lab[c])
        n+=stat(lab)>=o
    print(nm,'empty/some rate ratio %.2f'%o,'as large by shuffling %.4f'%(n/4000))
    q=sorted(X,key=lambda g:-g[1])[:6]; print('  longest',[(round(g[1]/72000,1),g[4],g[5],g[2]) for g in q])
long=[g for g in NT if g[1]<=36000]; print('nether without trips over half an hour: empty',rate([g for g in long if g[0]==0]),'1-23',rate([g for g in long if g[0] in(1,2)]),'24+',rate([g for g in long if g[0]>=3]))
q=lambda X:sorted(X)[len(X)//2] if X else None
print('nether, minutes to the death, median: empty',q([g[1]/1200 for g in NT if g[2] and g[0]==0]),'1-23',q([g[1]/1200 for g in NT if g[2] and g[0] in(1,2)]),'24+',q([g[1]/1200 for g in NT if g[2] and g[0]>=3]))
# time by what is in the bag
tb=collections.Counter()
for k,v in V.items():
    P=v['P']+[(v['t1'],None)]
    for a,z in zip(P,P[1:]): tb[nb(a[1])]+=z[0]-a[0]
t=sum(tb.values()); print('share of all player time by the bag',{f'{bins[i][0]}-{bins[i][1]}':round(tb[i]/t,2) for i in sorted(tb)})
# --- the players in question
A=[('c74',)+k for k in [('202','Kindred',140123),('20261030','Kindred',102987),('20261030','Echo',131341),('20261030','Echo',266679),('303','Kindred',109241),('303','Sol',268220),('303','Echo',162759),('31102026','Sol',174882),('404','Kindred',193994),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',110703),('707','Kindred',246960),('707','Kindred',274944),('707','Sol',29323),('707','Sol',180680),('707','Sol',203997),('707','Sol',226232),('8675309','Sol',196182)]]
E2=[(x['b'],x['s'],x['p'],x['d'],x['t']) for x in E if x['d'] and x['d']-x['t']>600 and not x['e']]
lives={}
def life(b,s,p,T): return next(k for k,v in V.items() if k[:3]==(b,s,p) and v['dead'] and abs(v['t1']-T)<=2)
g20=[life(*k) for k in A]; g56=sorted({life(*k[:4]) for k in E2}-set(g20)); print('the 20:',len(g20),'lives; the never ate again: episodes',len(E2),'lives besides the 20',len(g56))
rod=re.compile(r'water (none|\d+ off); a rod (none|held|could be made)')
for nm,X in(('20',g20),('others',g56)):
    mx=[];mxago=[];ent=[];kind=collections.Counter();last=[];w=collections.Counter();never=0;empt=[];use=collections.Counter();out=[]
    for k in X:
        v=V[k];P=v['P'];m=max(x for _,x in P); T=v['t1']; mx.append(m)
        hurt=[t for t,x in v['h'] if x<=10]; good=[t for t,x in v['h'] if x>10]; tr=next((t for t in hurt if not good or t>good[-1]),T) # the last time it went to 10 or less, for good
        tm=[t for t,x in P if x==m][-1]; mxago.append((T-tm)/1200)
        en=[e for e in v['entries'] if e[0]<=tr]; e=en[-1] if en else None; ent.append(e and (e[1],e[2])); 
        z=[t for t,x in P if x>0]; le=None
        if z:
            i=max(j for j,(t,x) in enumerate(P) if x>0); le=P[i+1][0] if i+1<len(P) else T
            # each piece eaten: was it hurt (16 or less) or well as it ate
            for u in v['eat']:
                h=[x for t,x in v['h'] if u-1200<=t<=u]; use['hurt' if h and min(h)<=16 else 'well' if h else 'not told']+=1
        else: never+=1
        empt.append((tr-(le if le is not None else v['t0']))/1200)
        ln=[rod.search(l) for t,l in v['ev'] if 'sets out hurt' in l]; ln=[q for q in ln if q]
        near=any(q[1]!='none' and int(q[1].split()[0])<=32 for q in ln); far=any(q[1]!='none' and int(q[1].split()[0])<=64 for q in ln); r=any(q[2]!='none' for q in ln); both=any(q[2]!='none' and q[1]!='none' and int(q[1].split()[0])<=32 for q in ln)
        w['water 32']+=near;w['water 64']+=far;w['rod']+=r;w['both 32']+=both;w['errands told']+=bool(ln)
        out.append((k,m,round((T-tm)/1200,1),e and e[1:],round(empt[-1],1),len(v['eat']),round((T-v['t0'])/1200,1)))
    print('---',nm,'lives',len(X)); print('most held at once',sorted(mx),'median',S.median(mx),'| none in that life',sum(x==0 for x in mx),'| 24 or more',sum(x>=24 for x in mx)); print('at last going down',collections.Counter((e[0],f'{bins[nb(e[1])][0]}-{bins[nb(e[1])][1]}') if e else 'never went down' for e in ent)); print('bag empty before the last hurt, min: median %.1f'%S.median(empt),'over 5 min',sum(x>5 for x in empt),'still something',sum(x<0 for x in empt),sorted(round(x) for x in empt)); print('meals by health within a minute before',use); print(w)
    if nm=='20':
        for o in out: print('   ',o)
