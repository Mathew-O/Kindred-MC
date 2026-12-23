"""e40c14's official stuck minutes by what held the player, cut by the rules of docs/evidence/E-40-e40c13-stuck.md section 2.
The portal walk is split by the replay's pack (a pickaxe or not), the distance across to the portal the player was walking to (12 or
less is over it), and liquid in that player's own dig refusals of that life. LAT is this batch's own reading of each stalled leg."""
import collections, glob, json, re
S='101 202 20261030 303 31102026 404 505 606 707 8675309'.split()
R=collections.defaultdict(list)
for s in S:
    for p in glob.glob(f'x/e40-seed-{s}/replays/*/*/replay.json'):
        k,t=p.split('/')[-2].rsplit('-',1); R[s,k].append((int(t),p))
G={}
for l in open('out.txt'):
    if l.startswith((' ','LATCHED')): continue
    s,k,t=l.split()[:3]; G[s,k,int(t)]=re.sub(r'^.*?\)\s*','',l.strip(),count=1)
LAT={('505','Echo'):'FLOOD',('505','Sol'):'FLOOD',('101','Echo'):'FLOOD',('303','Sol'):'WALK',('505','Kindred'):'WALK',('20261030','Echo'):'FAR',('404','Sol'):'FAR',('202','Sol'):'FAR',('202','Kindred'):'FAR',
     ('303','Kindred'):'BARE',('101','Kindred'):'PREP',('707','Sol'):'PREP',('8675309','Sol'):'WATER'}
M=collections.Counter(); W=collections.defaultdict(collections.Counter); rows=[]
def add(c,s,k,m): M[c]+=m; W[c][s+' '+k]+=m
for s in S:
    con=[re.sub(r'\[Server thread/INFO\]:? ?','',l) for l in open(f'../e40c14/run/{s}/console.txt',errors='replace')]
    for k,p in json.load(open(f'{s}-eval.json'))['players'].items():
        # portals this player walked to, and liquid refusals, with ticks from the nearest line that has one
        tick=0; por=[]; liq=[]
        for l in con:
            m=re.search(r'\btick (\d+)',l)
            if m and int(m[1])<=288000: tick=max(tick,int(m[1]))
            if not re.search(r'\b%s\b'%k,l): continue
            m=re.search(r'the walk to the portal, (-?\d+), (-?\d+), (-?\d+)|the portal at (-?\d+), (-?\d+), (-?\d+)',l)
            if m: por.append((tick,tuple(int(x) for x in m.groups() if x is not None)))
            if 'liquid' in l and 'dig down' in l: liq.append(tick)
            if ' died at ' in l: liq.append(-tick)
        for q in p['stuck']:
            t=q['tick']; r=[x for x in R[s,k] if 0<=x[0]-t<=400]; j=json.load(open(min(r)[1])) if r else None
            pk=None if j is None else sum('pickaxe' in i['stack']['id'] for i in j['inventory']); d=re.sub(r'^\d+% ','',G.get((s,k,t)) or (j or {}).get('stage','')); w=None; lq=False
            if 'Back through the portal for food' in d: c='BACK'
            elif re.match(r'End: (Fortress|Blaze)',d): c='FORT'
            elif d.startswith('End: Prepare'): c='PREP'
            elif d.startswith('End: Nether'):
                near=min(por,key=lambda x:abs(x[0]-t),default=None); w=None if near is None else round(((near[1][0]-q['x'])**2+(near[1][2]-q['z'])**2)**.5); y=None if near is None else q['y']-near[1][1]
                lq=any(0<x<=t+2400 and not any(x<-z<t for z in liq if z<0) for x in liq)
                c='?' if w is None else 'WAYIN' if y<=4 and w<=12 else 'FLOOD' if w<=14 and lq else ('BARE' if not pk else 'OVER') if w<=14 else 'WALK' if pk else 'FAR'
            elif 'Cast' in d: c='CAST'
            elif d.startswith('Wood'): c='WOOD'
            elif d.startswith(('Iron','Portal')): c='IRON'
            else: c='OTHER'
            add(c,s,k,3); rows.append((c,s,k,t,'pick',pk,'across',w,'liquid',lq,(q['x'],q['y'],q['z']),d[:90]))
        m=p['legLatchedTicks']/1200
        if m: add(LAT.get((s,k),'OTHER'),s,k,m)
T=sum(M.values()); print('total',round(T,1))
for c,m in M.most_common(): print(f'{c:6}{m:7.1f} {100*m/T:5.1f}% | '+', '.join(f'{a} {v:.0f}' for a,v in W[c].most_common(9)))
for r in sorted(rows,key=lambda r:(r[0],r[1],r[2],r[3])): print(*r)
