"""F-25c4ib: the kept ground round each place, slice by slice. GAMES=... PLACES=... show.py N,N,..."""
import json,os,re,sys,glob,math
from pathlib import Path
S,G=Path(os.environ['GAMES']),json.load(open(os.environ['PLACES']))  # the stays of scan.py by place, longest first
def cell(s):
    b=re.split(r'[\[{]',s)[0].replace('minecraft:','')
    if b.endswith('air'): return '.'
    m=re.search(r'level[:=]"?(\d+)',s); lv=m[1] if m else '0'
    if b=='water': return 'W' if lv=='0' else 'w'
    if b=='lava': return 'L' if lv=='0' else 'l'
    if 'waterlogged:true' in s or 'seagrass' in b or 'kelp' in b: return '~'
    if b in('gravel','sand','red_sand'): return 'g'
    if b in('dirt','grass_block','clay','moss_block','coarse_dirt','mud'): return 'd'
    if b in('cobblestone','cobbled_deepslate'): return 'C'
    if b=='bedrock': return 'B'
    if b=='obsidian': return 'O'
    if b=='nether_portal': return 'P'
    if b in('stone','deepslate','granite','diorite','andesite','tuff','netherrack','blackstone','basalt','calcite','sandstone') or b.endswith('_ore'): return '#'
    if any(q in b for q in('grass','fern','torch','vine','roots','carpet','fungus','lichen','flower','dripleaf','mushroom','sprouts')): return ','
    return '?'
def load(d):
    j=json.load(open(d+'/replay.json')); B={}
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"]+)"',open(d+'/replay.snbt').read()): B[tuple(map(int,m.groups()[:3]))]=m[4]
    return j,B
def kept(g):
    x=g[0]; f=S/x['batch']/x['seed']; out=[]
    for p in glob.glob(f"{f}/replays/*/{x['who']}-*/replay.json"):
        j=json.load(open(p))
        if any(y['t0']-50<=j['tick']<=y['end'] for y in g): out.append((j['tick'],p[:-12]))
    return sorted(out)
def show(n,which=None,R=6,up=5,dn=2):
    g=G[n-1]; K=kept(g); x=g[0]
    print(f"\n#{n} {x['batch']} {x['seed']} {x['who']} kept {len(K)}: {[k for k,_ in K][:12]}")
    if not K: return
    t,d=K[which if which is not None else len(K)//2]; j,B=load(d); inv={}
    for i in j['inventory']: k=i['stack']['id'].replace('minecraft:',''); inv[k]=inv.get(k,0)+i['stack']['count']
    a=[math.floor(v) for v in j['at']]; o=j['origin']
    print(f" tick {t} at {[a[i]+o[i] for i in range(3)]} +{j['at'][1]%1:.2f} hp {j['health']:.1f} food {j['food']} air {j['air']} {j['dimension'][10:]} | {j['stage'][:110]}\n  ",{k:v for k,v in sorted(inv.items(),key=lambda q:-q[1])[:12]},[k for k in inv if 'pickaxe' in k or 'bucket' in k])
    ys=range(a[1]+up,a[1]-dn-1,-1); print('     '+' '.join(f'y{y+o[1]:<{2*R}}' for y in ys))
    for z in range(a[2]-R,a[2]+R+1):
        print('     '+' '.join(''.join('@' if (X,y,z)==(a[0],a[1],a[2]) else (cell(B[(X,y,z)]) if (X,y,z) in B else '.' if 0<=X<j['size'][0] and 0<=y<j['size'][1] and 0<=z<j['size'][2] else ' ') for X in range(a[0]-R,a[0]+R+1)) for y in ys))
if __name__=='__main__':
    for n in map(int,sys.argv[1].split(',')): show(n,int(sys.argv[2]) if len(sys.argv)>2 else None)
