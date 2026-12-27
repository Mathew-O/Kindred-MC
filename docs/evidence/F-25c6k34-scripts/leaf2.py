import pickle,re,math,json,collections,sys
sys.path.insert(0,sys.argv[1]); from tl import load
out=pickle.load(open('leaf.pkl','rb')); C={}
def tod(b,s):
    # world clock at a tick, from the kept moments of that game
    return sorted((r[1],r[3]['timeOfDay']) for o in out if o['b']==b and o['s']==s for r in o['dr'])
clk={}
res=[]
for o in out:
    k=(o['b'],o['s'])
    if k not in clk: clk[k]=tod(*k)
    near=min(clk[k],key=lambda c:abs(c[0]-o['T']))
    o['tod0']=(near[1]+o['T0']-near[0])%24000; o['todd']=(near[1]+o['T']-near[0])%24000
    o['off']=abs(near[0]-o['T'])
print('clock from a moment within',max(o['off'] for o in out))
night=[o for o in out if 12500<=o['tod0']<=23460]
print('trouble began at night by the clock',len(night))
def blocks(f):
    return {tuple(map(int,m.groups()[:3])):m[4] for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([\w]+)',open(f).read())}
c=collections.Counter(); rows=[]
for o in night:
    d=[r for r in o['dr'] if r[2]=='death' and abs(r[1]-o['T'])<1500]
    c['death moment kept',bool(d)]+=1
    under=[]
    for r in sorted(o['dr'],key=lambda r:abs(r[1]-o['T0'])):
        j=r[3]
        org=j['origin']; W=None
        for name,cell in (('start',o['g']),('death',o['at'])):
            x,y,z=[cell[i]-org[i] for i in range(3)]
            if all(0<=v<j['size'][i] for i,v in enumerate((x,y,z))):
                if W is None: W=blocks(r[4])
                b=next((W[x,k,z] for k in (y-1,y,y-2) if (x,k,z) in W and W[x,k,z] not in('air','cave_air')),None); under.append((name,r[2],r[1]-o['T'],b))
    o['under']=under; rows.append(o)
    tree=[u for u in under if u[3] and ('leaves' in u[3] or 'log' in u[3])]
    if tree or not under: print(o['b'],o['s'],o['p'],o['T'],'began',o['T0']-o['T'],o['place'],o['why'],'g',o['g'],'at',o['at'],tree[:5] or 'NO BLOCKS KNOWN')
print(c, 'night deaths with the start cell known',sum(any(u[0]=='start' for u in o['under']) for o in night))
pickle.dump(night,open('leafn.pkl','wb'))
