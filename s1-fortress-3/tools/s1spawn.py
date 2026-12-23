"""Blaze spawners of each kept world (read only) and how near the fortress player came to one, from goal lines."""
import json,re,math,sys,os,glob
from pathlib import Path
S=Path('/tmp/claude-0/s/794323434086/scratchpad'); sys.path.insert(0,str(S/'wt-read14/tools/corpus')); import boxdump as B
sp={}
for w in (S/'s1w').iterdir():
    r=[p for p in w.glob('w/**/DIM-1/region')]; 
    if not r: print(w.name,'no region'); continue
    out=[]
    for f in r[0].glob('*.mca'):
        rx,rz=map(int,f.name.split('.')[1:3])
        for cx in range(32):
            for cz in range(32):
                try: c=B.chunk(str(r[0]),rx*32+cx,rz*32+cz)
                except Exception: c=None
                for e in (c or {}).get('block_entities',[]) or []:
                    if 'spawner' in e.get('id','') and 'blaze' in str(e.get('SpawnData','')): out.append((e['x'],e['y'],e['z']))
    sp[w.name]=out
json.dump(sp,open(S/'s1spawn.json','w')); print({k:len(v) for k,v in sp.items()})
T=lambda l:sum(int(x)*k for x,k in zip(l[1:9].split(':'),(3600,60,1)))
for b in('s2a','s2b'):
    J=json.load(open(S/f'{b}.json')); n=0
    for d in sorted((S/b).glob('*/e40-seed-*/*-r[12]')):
        P=J[d.name]['player']; w=d.name.rsplit('-r',1)[0]; rate=json.load(open(d/'run.json'))['ticksASecond']; near=1e9; t16=None; t0=None; st=None; bf=None
        for l in open(d/'console.txt',errors='replace'):
            if not re.match(r'\[\d\d:',l) or not re.search(r'\b%s\b'%P,l): continue
            if ' died at ' in l: break
            m=re.search(r'goal at (-?\d+) (-?\d+) (-?\d+):',l)
            if m and sp.get(w):
                t0=T(l) if t0 is None else t0; q=min(math.dist(tuple(map(int,m.groups())),x) for x in sp[w]); st=q if st is None else st; near=min(near,q)
                if q<=16 and t16 is None: t16=round((T(l)-t0)*rate)
        n+=t16 is not None; print(b,d.name,'spawner: start',st and round(st),'nearest',round(near) if near<1e9 else None,'within 16 at',t16,'first blaze fight',J[d.name]['blaze'],'rods',J[d.name]['rods'])
    print(b,'runs within 16 of a spawner:',n)
