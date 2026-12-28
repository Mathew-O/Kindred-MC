"""The ground of a seed as made by a plain server of the pinned game: per column the top block's height (no leaves) and whether it is water. For diagnosis only."""
import struct,zlib,sys,os,pickle,re
import numpy as np
W=os.environ.get('GROUND','ground')+'/'
def nbt(b):
    p=0
    def rd(f):
        nonlocal p
        n=struct.calcsize(f);v=struct.unpack_from(f,b,p)[0];p+=n;return v
    def st():
        nonlocal p
        n=rd('>H');v=b[p:p+n].decode('utf8','replace');p+=n;return v
    def pay(t):
        nonlocal p
        if t==1:return rd('>b')
        if t==2:return rd('>h')
        if t==3:return rd('>i')
        if t==4:return rd('>q')
        if t==5:return rd('>f')
        if t==6:return rd('>d')
        if t==7:
            n=rd('>i');v=b[p:p+n];p+=n;return v
        if t==8:return st()
        if t==9:
            e=rd('>b');n=rd('>i');return [pay(e) for _ in range(n)]
        if t==10:
            d={}
            while True:
                e=rd('>b')
                if e==0:return d
                k=st();d[k]=pay(e)
        if t==11:
            n=rd('>i');v=np.frombuffer(b,'>i4',n,p);p+=4*n;return v
        if t==12:
            n=rd('>i');v=np.frombuffer(b,'>i8',n,p);p+=8*n;return v
    t=rd('>b');st();return pay(t)
def unpack(a,bits,n):
    per=64//bits;a=a.astype('>u8').astype(np.uint64);i=np.arange(n);return ((a[i//per]>>((i%per)*bits).astype(np.uint64))&np.uint64((1<<bits)-1)).astype(int)
def column(sec):
    pal=[q['Name'][10:] for q in sec['block_states']['palette']]
    if len(pal)==1: return pal,np.zeros(4096,int)
    return pal,unpack(sec['block_states']['data'],max(4,(len(pal)-1).bit_length()),4096)
def load(seed,R=416):
    f=W+f'map-{seed}.p'
    if os.path.exists(f): return pickle.load(open(f,'rb'))
    H=np.full((2*R,2*R),-999);T=np.zeros((2*R,2*R),dtype=object)
    d=W+f'{seed}/world/region/'
    for n in os.listdir(d):
        b=open(d+n,'rb').read()
        if len(b)<8192: continue
        for i in range(1024):
            o=int.from_bytes(b[4*i:4*i+3],'big')*4096
            if not o: continue
            l=struct.unpack_from('>i',b,o)[0]; c=nbt(zlib.decompress(b[o+5:o+4+l]))
            if c.get('Status')!='minecraft:full': continue
            X,Z=c['xPos']*16+R,c['zPos']*16+R
            if not(0<=X<2*R and 0<=Z<2*R): continue
            h=unpack(c['Heightmaps']['MOTION_BLOCKING_NO_LEAVES'],9,256)-64; S={s['Y']:s for s in c['sections'] if 'block_states' in s}; C={}
            for k in range(256):
                x,z=k%16,k//16;y=h[k]-1;q=y>>4
                if q not in S: continue
                if q not in C: C[q]=column(S[q])
                pal,v=C[q]; H[X+x,Z+z]=y+1; T[X+x,Z+z]=pal[v[(y&15)*256+z*16+x]]
    pickle.dump((H,T),open(f,'wb')); return H,T
if __name__=='__main__':
    for s in sys.argv[1:]:
        H,T=load(s); wet=(T=='water')|(T=='ice'); print(s,'read',round((H>-999).mean(),3),'water',round(wet.mean(),2))
