import struct,zlib,gzip,sys,pickle
def nbt(b):
    p=[0]
    def r(f): 
        n=struct.calcsize(f); v=struct.unpack_from(f,b,p[0])[0]; p[0]+=n; return v
    def s(): n=r('>H'); v=b[p[0]:p[0]+n].decode('utf8','replace'); p[0]+=n; return v
    def pay(t):
        if t in(1,2,3,4,5,6): return r('>'+' bhiqfd'[t])
        if t==7: n=r('>i'); v=b[p[0]:p[0]+n]; p[0]+=n; return v
        if t==8: return s()
        if t==9: e=r('>b'); n=r('>i'); return [pay(e) for _ in range(n)]
        if t==10:
            d={}
            while True:
                e=r('>b')
                if e==0: return d
                k=s(); d[k]=pay(e)
        n=r('>i'); f={11:'i',12:'q'}[t]; v=struct.unpack_from('>%d%s'%(n,f),b,p[0]); p[0]+=n*struct.calcsize(f); return v
    r('>b'); s(); return pay(10)
def chunks(path):
    b=open(path,'rb').read()
    for i in range(1024):
        o=struct.unpack_from('>I',b,4*i)[0]; off=o>>8
        if not off: continue
        n,c=struct.unpack_from('>IB',b,off*4096); d=b[off*4096+5:off*4096+4+n]
        try: yield nbt(zlib.decompress(d) if c==2 else gzip.decompress(d) if c==1 else d)
        except Exception as e: print('bad',i,e)
def blocks(ch,want):
    for s in ch.get('sections',[]):
        bs=s.get('block_states'); 
        if not bs: continue
        pal=[x['Name'] for x in bs['palette']]; hit={i for i,n in enumerate(pal) if want(n)}
        if not hit: continue
        bx,by,bz=ch['xPos']*16,s['Y']*16,ch['zPos']*16
        if 'data' not in bs:
            for i in range(4096): yield (bx+(i&15),by+(i>>8),bz+(i>>4&15)),pal[0]
            continue
        n=max(4,(len(pal)-1).bit_length()); per=64//n; m=(1<<n)-1
        for i in range(4096):
            v=(bs['data'][i//per]>>(n*(i%per)))&m
            if v in hit: yield (bx+(i&15),by+(i>>8),bz+(i>>4&15)),pal[v]
if __name__=='__main__':
    from collections import Counter
    br=set(); sp=[]; pieces=[]; full=0; st=Counter(); wart=[]
    for ch in chunks(sys.argv[1]):
        st[ch.get('Status')]+=1
        for p,n in blocks(ch,lambda n:n in('minecraft:nether_bricks','minecraft:nether_brick_fence','minecraft:nether_brick_stairs','minecraft:spawner')):
            (sp.append(p) if n.endswith('spawner') else br.add(p))
        for k,v in ch.get('structures',{}).get('starts',{}).items():
            if v.get('Children'): pieces.append((k,ch['xPos'],ch['zPos'],[(c['id'],tuple(c['BB'])) for c in v['Children']]))
        for e in ch.get('block_entities',[]):
            if 'pawner' in e['id']: print('spawner entity',e['x'],e['y'],e['z'],str(e.get('SpawnData'))[:90])
    print(st); print('bricks',len(br),'spawners',sp)
    if br: print([ (min(p[i] for p in br),max(p[i] for p in br)) for i in range(3)])
    for k,x,z,c in pieces: print(k,x,z,len(c),Counter(i for i,_ in c).most_common(16))
    pickle.dump((br,sp,pieces),open(sys.argv[1]+'.pkl','wb'))
