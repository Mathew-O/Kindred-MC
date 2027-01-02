import struct,zlib,gzip,re,sys,functools
G='/tmp/claude-0/s/972100221791/scratchpad/gen/'
def nbt(b):
    p=0
    def rd(f):
        nonlocal p
        n=struct.calcsize(f); v=struct.unpack_from(f,b,p); p+=n; return v[0]
    def st():
        nonlocal p
        n=rd('>H'); s=b[p:p+n].decode('utf8','replace'); p+=n; return s
    def val(t):
        nonlocal p
        if t==1:return rd('>b')
        if t==2:return rd('>h')
        if t==3:return rd('>i')
        if t==4:return rd('>q')
        if t==5:return rd('>f')
        if t==6:return rd('>d')
        if t==7: n=rd('>i'); v=b[p:p+n]; p+=n; return v
        if t==8:return st()
        if t==9: k=rd('>b'); n=rd('>i'); return [val(k) for _ in range(n)]
        if t==10:
            d={}
            while True:
                k=rd('>b')
                if k==0:return d
                n=st(); d[n]=val(k)
        if t==11: n=rd('>i'); v=struct.unpack_from('>%di'%n,b,p); p+=4*n; return v
        if t==12: n=rd('>i'); v=struct.unpack_from('>%dQ'%n,b,p); p+=8*n; return v
    rd('>b'); st(); return val(10)
class World:
    def __init__(s,seed): s.seed=str(seed); s.c={}; s.over={}
    def chunk(s,cx,cz):
        if (cx,cz) in s.c: return s.c[cx,cz]
        r=None
        try:
            f=open(f'{G}{s.seed}/world/DIM-1/region/r.{cx>>5}.{cz>>5}.mca','rb'); h=f.read(4096); i=4*((cx&31)+(cz&31)*32); o=int.from_bytes(h[i:i+3],'big')
            if o:
                f.seek(o*4096); n=int.from_bytes(f.read(4),'big'); k=f.read(1)[0]; d=f.read(n-1); d=zlib.decompress(d) if k==2 else gzip.decompress(d)
                t=nbt(d)
                if t.get('Status','').endswith('full'):
                    r={}
                    for q in t['sections']:
                        bs=q.get('block_states'); 
                        if not bs: continue
                        pal=[e['Name'].split(':')[1] for e in bs['palette']]; r[q['Y']]=(pal,bs.get('data'),max(4,(len(pal)-1).bit_length()))
        except FileNotFoundError: pass
        s.c[cx,cz]=r; return r
    def get(s,x,y,z):
        if (x,y,z) in s.over: return s.over[x,y,z]
        c=s.chunk(x>>4,z>>4)
        if c is None: return None
        q=c.get(y>>4)
        if q is None: return 'air'
        pal,data,b=q
        if not data: return pal[0]
        i=((y&15)<<8)|((z&15)<<4)|(x&15); per=64//b
        return pal[(data[i//per]>>((i%per)*b))&((1<<b)-1)]
OPEN={'air','cave_air','void_air','fire','soul_fire','crimson_roots','warped_roots','nether_sprouts','crimson_fungus','warped_fungus','brown_mushroom','red_mushroom','glow_lichen','weeping_vines','weeping_vines_plant','twisting_vines','twisting_vines_plant','nether_wart','torch','wall_torch','soul_torch','redstone_torch','nether_portal','ladder'}
def is_open(b): return b in OPEN
def solid(b): return b is not None and b not in OPEN and b!='lava'
