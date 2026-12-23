import glob,os,re,struct,zlib,gzip,sys
from mca import nbt,blocks
from ey import errands
from rod import *
from collections import Counter
from multiprocessing import Pool
def one(s):
    f=f'c14/con/e40c14-7e487ea-{s}-console.txt'; L=load(f); reg=f'c14w/{s}/{s}/region'; files={}; cache={}
    def chunk(cx,cz):
        if (cx,cz) in cache: return cache[cx,cz]
        k=(cx>>5,cz>>5)
        if k not in files:
            p=f'{reg}/r.{k[0]}.{k[1]}.mca'; files[k]=open(p,'rb').read() if os.path.exists(p) else b''
        b=files[k]; W=set(); 
        if b:
            i=(cx&31)+(cz&31)*32; o=struct.unpack_from('>I',b,4*i)[0]; off=o>>8
            if off:
                n,c=struct.unpack_from('>IB',b,off*4096); d=b[off*4096+5:off*4096+4+n]; ch=nbt(zlib.decompress(d) if c==2 else gzip.decompress(d) if c==1 else d)
                ch['sections']=[x for x in ch.get('sections',[]) if x['Y']>=3]
                A={}
                for p,nm in blocks(ch,lambda n:n in('minecraft:water','minecraft:air')): A[p]=nm
                W={p for p,nm in A.items() if nm=='minecraft:water' and p[1]>=55 and A.get((p[0],p[1]+1,p[2]))=='minecraft:air'}
        cache[cx,cz]=W; return W
    out=[]
    for o in errands(f):
        if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
        a=o['pos'][0][1]; best=None
        for cx in range((a[0]-64)>>4,((a[0]+64)>>4)+1):
            for cz in range((a[2]-64)>>4,((a[2]+64)>>4)+1):
                for p in chunk(cx,cz):
                    d=((p[0]-a[0])**2+(p[2]-a[2])**2)**.5
                    if d<=64 and (best is None or d<best): best=d
        st=rod=0; w=o['w']
        for i in range(o['i0'],0,-1):
            l=L[i]
            if w not in l: continue
            if w+' respawned at' in l: break
            m=re.search(w+r' picked up (\d+) minecraft:string',l); st+=int(m[1]) if m else 0
            if w+' native_craft COMPLETED [Craft bow' in l: st-=3
            if 'Craft fishing rod' in l: rod=1; st-=2
        out.append((s,w,o['t0'],re.sub(':.*','',o['end']),best,st,rod,a[1]))
    return out
if __name__=='__main__':
    S_=[os.path.basename(p) for p in glob.glob('c14w/*') if os.path.isdir(p)]
    with Pool(3) as P_: R=[r for x in P_.map(one,S_) for r in x]
    print(len(R)); W=[r for r in R if r[4] is not None]; Z=[r for r in R if r[5]>=2 or r[6]]
    c=lambda X:(len(X),dict(Counter(r[3] for r in X)))
    print('surface water within 64 across',c(W)); print('  within 32',c([r for r in W if r[4]<=32])); print('  within 12',c([r for r in W if r[4]<=12]))
    print('two string picked up in this life, or a rod',c(Z)); print('both, within 64',c([r for r in Z if r[4] is not None])); print('  both, at Y50 or up',c([r for r in Z if r[4] is not None and r[7]>=50]))
    for r in R:
        if r[3]=='died': print(r)
