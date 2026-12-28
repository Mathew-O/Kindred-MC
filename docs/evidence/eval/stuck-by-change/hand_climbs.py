"""F-25c4hg's count: climbs by hand, by its page's rules, on stuck_by_change's clock; the bag from its log line, else from a kept moment.

python3 hand_climbs.py <dir of games> ...
"""
import re,json,sys,glob,collections
from pathlib import Path
R=Path(__file__).resolve().parents[4];sys.path[:0]=[str(R/'tools/eval'),str(R/'docs/evidence/eval/e40c15')]
import stuck_by_change as B
SEAL={'minecraft:'+x for x in 'dirt cobblestone cobbled_deepslate stone andesite diorite granite tuff coarse_dirt netherrack'.split()}
def run(arm):
    C=[]
    for g in sorted(Path(arm).iterdir()):
        bags=collections.defaultdict(list)
        for f in glob.glob(f'{g}/replays/world/*/replay.json'):
            j=json.load(open(f));bags[j['player']].append((j['tick'],sum(i['stack'].get('count',1) for i in j['inventory'] if i['stack']['id'] in SEAL)))
        for w,p in B.players(g).items():
            c=None;cur=None;mk=None;dl=[-1]+sorted(p.deaths)+[10**9]
            def end():
                nonlocal c
                if c and c['steps']:
                    lo=max(d for d in dl if d<c['b'] or d==-1);hi=min(d for d in dl if d>=c['b'])
                    q=[(abs(x[0]-c['b']),x) for x in bags[w] if c['b']-1200<=x[0]<=c['e']+1200 and lo<x[0]<=hi]
                    c['rec']=min(q)[1][1] if q else None;C.append(c)
                c=None
            for t,x in p.lines:
                if re.match(rf'{w} (died|was |drowned)',x): end();cur=None;continue
                m=re.match(rf'F-25c6k3j: {w} Prepare makings → \S+\s+\((.*?)\) for (\w+)',x)
                if m: mk=(m[1],m[2]);continue
                m=re.match(rf'F-25c4hg: {w} .*?blocks in its bag (\d+), blocks to go (\S+)',x)
                if m and c is not None: c.setdefault('line',int(m[1]));continue
                m=re.match(rf'{w} native_(\w+) (COMPLETED|CANCELLED|BLOCKED)[^\[]*\[([^\]]*)\]',x)
                if m:
                    if c is not None and cur is not None and 'by hand' in m[3]: c['mi']+=(t-cur)/1200;cur=None
                    if c is None or 'under the water' in m[3] or m[2]!='COMPLETED' or not m[3].startswith('Climb'): continue
                    if m[1]=='break' and 'by hand' in m[3]: c['br']+=1
                    if m[1]=='goto' and 'step up' in m[3]:
                        if c['br']: c['steps'].append((c['br'],c['mi']))
                        c['br']=0;c['mi']=0
                    continue
                m=re.match(rf'{w} goal at (\S+) (\S+) (\S+): (.*)',x)
                if not m: continue
                gl=m[4]
                if cur is not None and c is not None: c['mi']+=(t-cur)/1200
                cur=None
                if re.search(r'Climb (toward|out|to find)',gl):
                    if c is not None and t-c['e']>1200: end()
                    if c is None: c=dict(a=arm,s=g.name,w=w,b=t,e=t,y0=int(m[2]),br=0,mi=0,steps=[],lab=collections.Counter(),mk=collections.Counter(),back=0)
                    c['e']=t;c['y1']=int(m[2]);lab=re.search(r'Climb [a-z ]+',gl)[0].strip();c['lab'][lab]+=1
                    if lab.endswith('logs'): c['mk'][mk if mk and 'Prepare' in gl else ('stage '+gl.split(':')[0],'-')]+=1
                    c['back']+='way it came' in gl or 'way back' in gl
                    if 'by hand' in gl and 'under the water' not in gl: cur=t
            end()
    return C
sp=lambda c,n=10**9:sum(m*(b-1)/b for b,m in c['steps'][:n])
def out(c):
    if c['back']>=8: return 'turns (F-25c6k33)'
    if max(c['lab'],key=c['lab'].get).endswith('logs') and c['mk']:
        k=max(c['mk'],key=c['mk'].get)
        if 'crafting table' in k[0]: return 'table (gz)'
        if k[1]=='shield': return 'shield (gy)'
for arm in sys.argv[1:]:
    C=run(arm);G=collections.defaultdict(list)
    for c in C: G['all'].append(c);G[out(c) or 'LEFT'].append(c)
    for k,L in G.items():
        K=[(c,c.get('line',c['rec'])) for c in L if c.get('line',c['rec']) is not None]
        print(arm,'%-18s climbs %3d digging %6.1f most %6.1f | line %3d, recorded %3d | bag known %3d: most %6.1f SPARED %6.1f'%(k,len(L),sum(m for c in L for _,m in c['steps']),sum(map(sp,L)),sum('line' in c for c in L),sum(c['rec'] is not None for c in L),len(K),sum(sp(c) for c,_ in K),sum(sp(c,min(len(c['steps']),n)) for c,n in K)))
    big=sorted(G['LEFT'],key=sp,reverse=True)[:9]
    for c in big: print('    ',c['s'],c['w'],int(c['b']),int(c['e']),'steps',len(c['steps']),'most',round(sp(c),1),'line',c.get('line'),'rec',c['rec'],'back',c['back'],'Y',c['y0'],c['y1'],c['lab'].most_common(1)[0][0][-24:])
