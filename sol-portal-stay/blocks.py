"""python3 tools/blocks.py WORLD x0 y0 z0 x1 y1 z1 : the non-air blocks of a saved Overworld box."""
import sys,zlib,struct,gzip,io,math
from pathlib import Path
def nbt(b):
    f=io.BytesIO(b)
    def u(fmt): return struct.unpack('>'+fmt,f.read(struct.calcsize(fmt)))[0]
    def s(): return f.read(u('H')).decode('utf8','replace')
    def v(t):
        if t in (1,2,3,4,5,6): return u(' bhiqfd'[t])
        if t==7: return f.read(u('i'))
        if t==8: return s()
        if t==9: k=u('b'); return [v(k) for _ in range(u('i'))]
        if t==10:
            d={}
            while (k:=u('b')): n=s(); d[n]=v(k)
            return d
        if t==11: n=u('i'); return struct.unpack('>%di'%n,f.read(4*n))
        if t==12: n=u('i'); return struct.unpack('>%dq'%n,f.read(8*n))
    t=u('b'); s(); return v(t)
w=Path(sys.argv[1]); a=list(map(int,sys.argv[2:8])); C={}
def chunk(cx,cz):
    if (cx,cz) in C: return C[cx,cz]
    r=(w/'region'/('r.%d.%d.mca'%(cx>>5,cz>>5))).read_bytes(); i=4*((cx&31)+(cz&31)*32); o=int.from_bytes(r[i:i+3],'big')*4096
    n=struct.unpack('>I',r[o:o+4])[0]; k=r[o+4]; d=r[o+5:o+4+n]; C[cx,cz]=nbt(zlib.decompress(d) if k==2 else gzip.decompress(d) if k==1 else d); return C[cx,cz]
def at(x,y,z):
    for s in chunk(x>>4,z>>4)['sections']:
        if s['Y']==y>>4:
            p=s['block_states']['palette']; d=s['block_states'].get('data')
            if not d: return p[0]
            b=max(4,math.ceil(math.log2(len(p)))); per=64//b; i=((y&15)<<8)|((z&15)<<4)|(x&15)
            return p[((d[i//per]&(2**64-1))>>(b*(i%per)))&((1<<b)-1)]
for y in range(a[1],a[4]+1):
    print('y',y,'(rows: z; columns: x',a[0],'to',str(a[3])+')')
    for z in range(a[2],a[5]+1): print('  z',z,' | '.join(at(x,y,z)['Name'][10:] for x in range(a[0],a[3]+1)))
