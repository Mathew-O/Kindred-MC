"""The waits at Prepare with no pickaxe made since the last death: had the player picked up wood or stone enough for one since then?"""
import pickle,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
sp=pickle.load(open('spells.pkl','rb')); P=[k for k in sp if k.get('prep',0)*2>k['n']]; C={}; o=collections.Counter(); al=0
for k in P:
    key=(k['b'],k['s'])
    if key not in C:
        L,tick=load('../zom/d',*key); ev=collections.defaultdict(list)
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
            if not m: continue
            q=m[2]
            if q.startswith('died at'): ev[m[1]].append((tick(i),'died',0))
            elif 'native_craft COMPLETED' in q and 'pickaxe' in q or re.search(r'picked up \d+ minecraft:\w+_pickaxe',q): ev[m[1]].append((tick(i),'pick',0))
            else:
                z=re.search(r'picked up (\d+) minecraft:(\w+)',q)
                if z:
                    n=int(z[1]); w=z[2]
                    f='log' if w.endswith(('_log','_wood','_stem')) else 'plank' if w.endswith('_planks') else 'stick' if w=='stick' else 'stone' if w in('cobblestone','cobbled_deepslate','blackstone') else None
                    if f: ev[m[1]].append((tick(i),f,n))
        C[key]=ev
    E=[e for e in C[key][k['p']] if e[0]<=k['start']]; d=max((j for j,e in enumerate(E) if e[1]=='died'),default=-1); E=E[d+1:]
    if any(e[1]=='pick' for e in E): continue
    c=collections.Counter()
    for e in E: c[e[1]]+=e[2]
    pl=4*c['log']+c['plank']; w=k['prep']/15; al+=w
    # sticks are two planks for four; a wooden pickaxe is three planks and two sticks; a table four planks
    kind='wood for a pickaxe and a table (9 planks)' if pl>=9 else 'wood for one, a table needed (5 to 8)' if pl>=5 else 'some wood, too little' if pl>0 else 'no wood'
    o[kind+(', three stones too' if c['stone']>=3 else '')]+=w
print(round(al),'min'); [print('  ',round(v),k) for k,v in o.most_common()]
