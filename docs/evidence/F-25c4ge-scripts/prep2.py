import pickle,re,collections,sys,csv,glob,json
sp=pickle.load(open('spells.pkl','rb')); P=[k for k in sp if k.get('prep',0)*2>k['n']]
tot=sum(k['prep'] for k in P)/15
def kind(k):
    w=k['last']
    if not w: return 'nothing named'
    a=(w[1]+' | '+w[2]).lower()
    if w[1]=='died': return 'just died'
    for n,r in (('food',r'food|animals|hungr'),('flint (gravel)',r'flint|gravel'),('string',r'string|spider'),('wool',r'wool'),('logs',r'logs|sticks|planks'),('iron',r'iron'),('coal',r'coal|fuel'),('stone',r'stone|cobble'),('gold',r'gold')):
        if re.search(r,w[2].lower()): return n
    for n,r in (('food',r'food|animals'),('flint (gravel)',r'flint'),('wool',r'wool')):
        if re.search(r,a): return n
    if re.search(r'sword|shield|pickaxe|kit|boots|helmet|armour|chest',w[1].lower()): return 'kit: '+re.sub(r'-?\d+','#',w[1]).lower()+' / '+re.sub(r'-?\d+','#',w[2]).lower()[:40]
    return 'other: '+re.sub(r'-?\d+','#',w[1])[:40]
c=collections.defaultdict(collections.Counter)
for k in P: c[kind(k)][k['b']]+=k['prep']/15; c['all'][k['b']]+=k['prep']/15
for n,v in sorted(c.items(),key=lambda x:-sum(x[1].values()))[:30]: print(round(sum(v.values())),n,{a:round(b) for a,b in v.items()})
