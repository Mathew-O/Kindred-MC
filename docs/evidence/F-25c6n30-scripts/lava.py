# Nether deaths, all lives: lava touched in the last 300 ticks, and a foe on it (a fight, a blow or "a hostile mob is attacking") in the 200 before it first did
import csv,re,glob,collections
from ep import load
C={}; c=collections.Counter(); arm={'A':'a16','B':'b16'}
for d in csv.DictReader(open('deaths.csv')):
    if d['world']!='Nether': continue
    k=(arm[d['batch']],d['seed'])
    if k not in C: C[k]=load(glob.glob(f'z{k[0]}/{k[1]}/*/console.txt')[0])
    L,tick=C[k]; p=d['player']; T=int(d['tick']); c[d['batch'],'nether']+=1
    e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {T},' in l)
    lo=e
    while lo>0 and tick(lo)>T-520: lo-=1
    W=[(tick(i)-T,L[i]) for i in range(lo,e+1) if p in L[i][:16]]
    touch=[t for t,l in W if t>-300 and re.search(r'by [^;]*\blava \d|in lava with|saw (in )?lava (at its feet|under it)|saw in lava|swim in lava',l)]
    if not touch: continue
    t0=min(touch); foe=[l for t,l in W if t0-200<=t<=t0+20 and re.search(r'fight starts|hostile mob is attacking|fight ends|hurt fast.*by [^;]*(cube|blaze|ghast|skeleton|piglin|hoglin|ghast|enderman|fireball|arrow)|fight back',l)]
    hurt=[l for t,l in W if re.search(r'by [^;]*\blava \d',l)]; lavad='swim in lava' in d['death']
    kind='DEATH IN/BY LAVA' if lavad or hurt else 'only near'
    c[d['batch'],kind,'foe' if foe else 'none']+=1
    print(d['batch'],d['seed'],p,T,'life',d['life'],'|',d['death'],'|',kind,'| lava at',t0,'| foe',bool(foe),'|',(foe[0][:90] if foe else ''))
print(dict(c))
