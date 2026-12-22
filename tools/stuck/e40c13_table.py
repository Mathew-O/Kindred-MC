"""The official stuck minutes of e40c13's ten seeds by what held the player (docs/evidence/E-40-e40c13-stuck.md).

Run in a directory with, for each seed: <seed>-eval.json (the seed artifact's eval-result.json), the artifact itself unpacked at
x/e40-seed-<seed>/, and out.txt, what goals.py prints for the ten consoles. LAT and OV are this batch's own readings, by hand: the
player whose latched minutes are whose, and the spells whose goal's words do not say what held them. Another batch needs its own.
"""
import collections
import glob
import json
import re
S='101 202 303 404 505 606 707 8675309 20261030 31102026'.split()
R=collections.defaultdict(list)
for p in glob.glob('x/e40-seed-*/**/replay.json',recursive=True):
    s=p.split('/')[1][9:]; k,t=p.split('/')[-2].rsplit('-',1); R[s,k].append((int(t),p))
def spells():
    G={}
    for l in open('out.txt'):
        if l.startswith((' ','LATCHED')): continue
        s,k,t=l.split()[:3]; G[s,k,int(t)]=re.sub(r'^.*?\)\s*','',l.strip(),count=1)
    for s in S:
        for k,p in json.load(open(f'{s}-eval.json'))['players'].items():
            for q in p['stuck']:
                t=q['tick']; r=[x for x in R[s,k] if 0<=x[0]-t<=400]
                j=json.load(open(min(r)[1])) if r else None
                pk=None if j is None else sum(1 for i in j['inventory'] if 'pickaxe' in i['stack']['id'])
                yield s,k,t,(q['x'],q['y'],q['z']),G.get((s,k,t),''),(j or {}).get('stage',''),pk,j
N=dict(BARE='No pickaxe, over its portal (within ~12 across): the dig refused, "cannot break"',FAR='No pickaxe, below ground, far from its portal',WALK='Has a pickaxe, walk to a portal far below gets no nearer',FLOOD='Over its portal in or under water: digs refused for liquid',WAYIN='At the portal\'s level, its ways in spent',FORT='Looking for the fortress or its blazes',BACK='"Back through the portal for food": walk refused, too far for one route',PREP='Prepare: no pickaxe, sword, food or logs to be had',WOOD='Wood: no logs or no way up to them',CAST='Casting the frame, or lava for it',IRON='Mining iron, coal, furnace, a table',OTHER='One-offs')
LAT={('404','Sol'):'BARE',('20261030','Sol'):'BARE',('101','Kindred'):'BARE',('303','Kindred'):'BARE',('31102026','Sol'):'BARE',('505','Kindred'):'FLOOD',('505','Echo'):'FLOOD',('606','Kindred'):'FLOOD',('505','Sol'):'WALK',('101','Sol'):'FAR',('606','Echo'):'FAR',('404','Echo'):'FAR',('20261030','Echo'):'FAR',('404','Kindred'):'WAYIN',('707','Echo'):'PREP'}
OV={('303','Kindred',85800):'FLOOD',('404','Kindred',234220):'WAYIN',('505','Kindred',150940):'FAR',('606','Kindred',192760):'FLOOD',('707','Sol',105920):'PREP',('707','Sol',159100):'PREP',('8675309','Echo',234520):'FAR',('20261030','Sol',129260):'WALK',('101','Kindred',276460):'BARE',('31102026','Kindred',147260):'WALK',('606','Kindred',28000):'IRON',('606','Kindred',61280):'CAST',('606','Kindred',67180):'CAST',('8675309','Kindred',139000):'CAST',('404','Kindred',51740):'CAST',('303','Echo',153960):'BACK',('606','Kindred',102260):'FORT',('31102026','Sol',110720):'FAR'}
M=collections.Counter(); W=collections.defaultdict(collections.Counter); B=collections.defaultdict(collections.Counter); rows=[]
def add(g,s,k,m): M[g]+=m; W[g][s+' '+k]+=m; B[s][g]+=m
for s,k,t,at,g,st,pk,j in spells():
    x=(g or st); d=re.sub(r'^\d+% ','',x)
    if (s,k,t) in OV: c=OV[s,k,t]
    elif 'Back through the portal for food' in d: c='BACK'
    elif re.match(r'End: (Fortress|Blaze)',d): c='FORT'
    elif d.startswith('End: Prepare'): c='PREP'
    elif d.startswith('End: Nether'): c=LAT.get((s,k),'OTHER')
    elif 'Cast' in d: c='CAST'
    elif d.startswith('Wood'): c='WOOD'
    elif d.startswith('Iron'): c='IRON'
    else: c='OTHER'
    add(c,s,k,3); rows.append((c,s,k,t,pk,d[:80]))
for s in S:
    for k,p in json.load(open(f'{s}-eval.json'))['players'].items():
        m=p['legLatchedTicks']/1200
        if m: add(LAT.get((s,k),'OTHER'),s,k,m)
T=sum(M.values()); print('total',round(T,1)); c=0
for g,m in M.most_common(): c+=m; print(f'{g:6}{m:7.1f} {100*m/T:5.1f}% cum {100*c/T:5.1f}% {N[g]} | '+', '.join(f'{w} {v:.0f}' for w,v in W[g].most_common(7)))
print(); 
for s in S: print(s,round(sum(B[s].values()),1),{g:round(v,1) for g,v in B[s].most_common()})
for r in sorted(rows): print(*r) if r[0] in('BARE','FAR','FLOOD','WALK','OTHER','BACK') else None
