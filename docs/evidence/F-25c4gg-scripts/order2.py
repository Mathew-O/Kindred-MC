"""At those waits: what the plan's own makings last said for the shield and the chestplate, in the five minutes before."""
import csv,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
X=collections.Counter();C={};c=collections.Counter();t=0;gave=collections.Counter()
for r in csv.DictReader(open('plate.csv')):
    k=(r['batch'],r['seed'])
    if k not in C:
        L,tick=load('../zom/d',*k); C[k]=[(tick(i),l) for i,l in enumerate(L) if 'Prepare makings' in l or 'goes on without, for the Nether trip' in l or re.match(r'\w+ died at',l)]
    a=int(r['start']); w=float(r['minutes']); t+=w
    B=[(x,l) for x,l in C[k] if r['player'] in l[:60] and x<=a+60]; d=max((j for j,(x,l) in enumerate(B) if ' died at ' in l),default=-1); B=B[d+1:]
    g=[l for x,l in B if 'goes on without' in l]; plate='iron chestplate' in ' '.join(g).replace('_',' '); sh='shield' in ' '.join(g)
    gave['chestplate given up' if plate else 'chestplate still wanted']+=w
    X['g' if plate else 'w', r['health']=='ok' and (r['iron'].startswith('raw') or r['iron'] in('known within 32','known within 64'))]+=w
    m=[re.search(r'makings → (\w+).*? for (\w+)',l) for x,l in B if x>=a-6000 and 'makings' in l]; m=[x for x in m if x]
    c[(m[-1][1]+' for '+m[-1][2]) if m else 'no makings line']+=w
import json; print("wanted and healthy and iron within 64 or raw:",round(sum(v for k,v in X.items() if k[0]=="w" and k[1])),"| given up, the same:",round(sum(v for k,v in X.items() if k[0]=="g" and k[1])))
print(round(t),{a:round(b) for a,b in gave.items()}); [print('  ',round(v),k) for k,v in c.most_common(12)]
