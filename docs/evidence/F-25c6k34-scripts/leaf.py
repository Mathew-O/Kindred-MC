"""Overworld deaths whose last trouble began at night: what the player stood on then, from the kept moments' blocks."""
import re,sys,json,glob,collections,csv,math
sys.path.insert(0,sys.argv[1]); from tl import load,THREAT
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309')
def blocks(f):
    W={}
    for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([\w]+)',open(f).read()): W[tuple(map(int,m.groups()[:3]))]=m[4]
    return W
cnt=collections.Counter(); kinds=collections.Counter(); out=[]
for b in ('c72','c73','c74'):
  for s in SEEDS:
    R=[]
    for f in glob.glob(f'r_{b}/a{s}/{s}/replays/*/*/replay.json'):
        j=json.load(open(f)); kinds[b,j.get('kind')]+=1
        if 'overworld' in j['dimension']: R.append((j['player'],j['tick'],j.get('kind'),j,f[:-4]+'snbt'))
    L,tick=load('../zom/d',b,s)
    cache={}
    for n,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (\w+), ([\w ]+)',l)
        if not m: continue
        p=m[1];T=int(m[6]); at=tuple(map(int,m.groups()[1:4])); cnt[b,'deaths']+=1
        # nether state
        own=[i for i in range(max(0,n-9000),n) if re.search(r'\b'+p+r'\b',L[i][:40]) and tick(i)>=T-6000]
        prev=max([i for i in own if L[i].startswith(p+' died at')],default=None)
        if prev is not None: own=[i for i in own if i>prev]
        th=[i for i in own if THREAT.search(L[i])]; st=th[-1] if th else n
        for i in reversed(th):
            if tick(st)-tick(i)>300: break
            st=i
        T0=tick(st)
        dr=[r for r in R if r[0]==p and abs(r[1]-T)<=1300 or r[0]==p and r[1]>=T-6000 and r[1]<=T]
        # where it stood when the trouble began: the last goal line before it, and the kept moments near
        g=next((tuple(map(int,q.groups())) for i in reversed([i for i in own if i<=st]) for q in [re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+):',L[i])] if q),at)
        out.append(dict(b=b,s=s,p=p,T=T,T0=T0,place=m[7]+'/'+m[8],why=m[5][:70],at=at,g=g,dr=dr))
print(kinds)
over=[o for o in out if any(True for r in o['dr'])]
print('deaths',len(out),'with an Overworld moment kept in its last 6,000 ticks',len(over))
import pickle; pickle.dump(out,open('leaf.pkl','wb'))
print(collections.Counter(o['place'] for o in out))
for o in out[:6]: print({k:v for k,v in o.items() if k!='dr'},[(r[1]-o['T'],r[2]) for r in o['dr']])
