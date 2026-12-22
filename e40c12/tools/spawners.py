"""Mob spawners in a kept world's Nether, read offline (diagnosis only): block entities of the region files round a point."""
import sys,zlib,gzip,struct,math,io
from pathlib import Path
def nbt(f):
    def s(): n=struct.unpack('>H',f.read(2))[0]; return f.read(n).decode('utf-8','replace')
    F={1:'>b',2:'>h',3:'>i',4:'>q',5:'>f',6:'>d'}
    def v(t):
        if t in F: return struct.unpack(F[t],f.read(struct.calcsize(F[t])))[0]
        if t==7: n=struct.unpack('>i',f.read(4))[0]; return f.read(n)
        if t==8: return s()
        if t==9:
            k=f.read(1)[0]; n=struct.unpack('>i',f.read(4))[0]; return [v(k) for _ in range(n)]
        if t==10:
            d={}
            while (k:=f.read(1)[0]): n=s(); d[n]=v(k)
            return d
        if t==11: n=struct.unpack('>i',f.read(4))[0]; f.read(4*n); return None
        if t==12: n=struct.unpack('>i',f.read(4))[0]; f.read(8*n); return None
    t=f.read(1)[0]; s(); return v(t)
D=Path(sys.argv[1]); P=[tuple(map(int,a.split(','))) for a in sys.argv[2:]]
out=[];chunks=0
rs={(math.floor((p[0]+dx)/512),math.floor((p[2]+dz)/512)) for p in P for dx in (-200,0,200) for dz in (-200,0,200)}
for rx,rz in rs:
    f=D/('r.%d.%d.mca'%(rx,rz))
    if not f.is_file(): continue
    b=f.read_bytes()
    for i in range(1024):
        o=int.from_bytes(b[4*i:4*i+3],'big')*4096
        if not o: continue
        n,c=struct.unpack('>IB',b[o:o+5]); raw=b[o+5:o+4+n]
        raw=zlib.decompress(raw) if c==2 else gzip.decompress(raw) if c==1 else raw
        chunks+=1
        if b'mob_spawner' not in raw: continue
        for e in nbt(io.BytesIO(raw)).get('block_entities',[]):
            if e.get('id')=='minecraft:mob_spawner': out.append((e['x'],e['y'],e['z'],e.get('SpawnData',{}).get('entity',{}).get('id')))
print('chunks read',chunks,'spawners',len(out))
for p in P:
    print('from',p); [print('   %.0f away (flat %.0f)'%(math.dist(p,q[:3]),math.hypot(p[0]-q[0],p[2]-q[2])),q) for q in sorted(out,key=lambda q:math.dist(p,q[:3]))[:4]]
