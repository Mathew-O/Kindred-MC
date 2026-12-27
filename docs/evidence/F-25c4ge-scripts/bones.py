"""Three wool of any colours in one pack with no bed: and was a bone, bone meal or white dye in it before the next night?"""
import re,sys,csv,collections,glob,json
sys.path.insert(0,sys.argv[1]); from tl import load
N=('Kindred','Sol','Echo'); NI=list(csv.DictReader(open('nights.csv')))
SE=[(b,s) for b in('c72','c73','c74') for s in('101','202','20261030','303','404','505','606','8675309')]
bad=0;n=0;cases=[]
for b,s in SE:
    L,tick=load('../zom/d',b,s); st={p:(collections.Counter(),[0,0]) for p in N}; hist={p:[] for p in N}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
        if not m: continue
        p,q=m[1],m[2]; w,x=st[p]; ch=False
        z=re.search(r'picked up (\d+) minecraft:(\w+)_wool\b',q)
        if z: w[z[2]]+=int(z[1]); ch=True
        z=re.search(r'picked up (\d+) minecraft:(bone|bone_meal|white_dye)\b',q)
        if z: x[0]+=int(z[1])*{'bone':3}.get(z[2],1); ch=True
        if re.search(r'native_discard COMPLETED \[Drop surplus bone',q): x[0]=0; ch=True
        if re.search(r'native_discard COMPLETED \[Drop surplus \w+ wool',q): w.pop(max(w,key=w.get,default=''),None); ch=True
        z=re.search(r'native_craft COMPLETED \[Craft (\w[\w ]*) bed\]',q)
        if z: c=z[1].replace(' ','_'); w[c]=max(0,w[c]-3); ch=True
        if ('died at ') in q[:9]: w.clear(); x[0]=0; ch=True
        if ch: hist[p].append((tick(i),{k:v for k,v in w.items() if v},x[0]))
    def at(p,t):
        r=(0,{},0)
        for h in hist[p]:
            if h[0]<=t: r=h
            else: break
        return r
    for f in glob.glob(f'r_{b}/a{s}/{s}/replays/*/*/replay.json'):
        o=json.load(open(f)); p=o['player']
        if p not in N: continue
        inv=collections.Counter()
        for y in o.get('inventory',[]): inv[y['stack']['id'][10:]]+=y['stack'].get('count',1)
        rw=sum(v for k,v in inv.items() if k.endswith('_wool')); rb=3*inv['bone']+inv['bone_meal']+inv['white_dye']; h=at(p,o['tick']-3); n+=1
        if (rw,rb>0)!=(sum(h[1].values()),h[2]>0): bad+=1; print('   differs',b,s,p,o['tick'],'really',rw,rb,'reckoned',sum(h[1].values()),h[2]) if bad<=12 else None
    # each player's spells with three or more wool and none three of a colour
    for p in N:
        a=None
        for j,(t,w,x) in enumerate(hist[p]+[(288000,{},0)]):
            mixed=sum(w.values())>=3 and max(w.values(),default=0)<3
            if mixed and a is None: a=(t,w,x)
            if a and not mixed:
                nx=next((int(r['dusk']) for r in NI if (r['batch'],r['seed'])==(b,s) and int(r['dusk'])>a[0]),288000)
                had=[h for h in hist[p] if a[0]<=h[0]<=t and h[2]>0]; first=a[0] if a[2]>0 else had[0][0] if had else None
                cases.append((b,s,p,a[0],a[1],'bone at the start' if a[2]>0 else '','next dusk',nx,'first bone',first,'IN TIME' if first is not None and first<=nx else 'later' if first and first<t else 'never','spell ends',t)); a=None
print(n,'moments,',bad,'differ'); [print(*c) for c in cases]
