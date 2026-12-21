import sys, struct, zlib, math
def nbt(b, i, t):
    if t==1: return struct.unpack_from('>b',b,i)[0], i+1
    if t==2: return struct.unpack_from('>h',b,i)[0], i+2
    if t==3: return struct.unpack_from('>i',b,i)[0], i+4
    if t==4: return struct.unpack_from('>q',b,i)[0], i+8
    if t==5: return None, i+4
    if t==6: return None, i+8
    if t==7: n=struct.unpack_from('>i',b,i)[0]; return None, i+4+n
    if t==8: n=struct.unpack_from('>H',b,i)[0]; return b[i+2:i+2+n].decode('utf-8','replace'), i+2+n
    if t==9:
        et=b[i]; n=struct.unpack_from('>i',b,i+1)[0]; i+=5; out=[]
        for _ in range(n): v,i=nbt(b,i,et); out.append(v)
        return out, i
    if t==10:
        d={}
        while True:
            tt=b[i]; i+=1
            if tt==0: return d, i
            n=struct.unpack_from('>H',b,i)[0]; k=b[i+2:i+2+n].decode(); i+=2+n
            d[k],i=nbt(b,i,tt)
    if t==11: n=struct.unpack_from('>i',b,i)[0]; return None, i+4+4*n
    if t==12:
        n=struct.unpack_from('>i',b,i)[0]; return list(struct.unpack_from('>%dq'%n,b,i+4)), i+4+8*n
    raise ValueError(t)
def chunk(path, cx, cz):
    with open(path,'rb') as f: data=f.read()
    idx=4*((cx&31)+(cz&31)*32); off=int.from_bytes(data[idx:idx+3],'big')
    if off==0: return None
    p=off*4096; ln=struct.unpack_from('>i',data,p)[0]; comp=data[p+4]
    raw=zlib.decompress(data[p+5:p+4+ln]) if comp==2 else None
    root,_=nbt(raw,3+struct.unpack_from('>H',raw,1)[0],10)
    return root
def block(sec, x, y, z):
    bs=sec.get('block_states'); pal=bs['palette']
    def name(e):
        props=e.get('Properties')
        return e['Name'].replace('minecraft:','')+('['+','.join(f'{k}={v}' for k,v in sorted(props.items()))+']' if props else '')
    if len(pal)==1 or 'data' not in bs: return name(pal[0])
    bits=max(4, math.ceil(math.log2(len(pal)))); per=64//bits
    i=((y&15)*16+(z&15))*16+(x&15); w=bs['data'][i//per] & ((1<<64)-1)
    return name(pal[(w>>((i%per)*bits)) & ((1<<bits)-1)])
reg, x0,x1,y0,y1,z0,z1 = sys.argv[1], *map(int, sys.argv[2:8])
cache={}
for y in range(y0,y1+1):
  for z in range(z0,z1+1):
    for x in range(x0,x1+1):
      cx,cz=x>>4,z>>4
      if (cx,cz) not in cache:
          r=chunk(reg,cx,cz); cache[(cx,cz)]={s['Y']:s for s in r['sections']} if r else None
      secs=cache[(cx,cz)]
      if secs is None: print(f'{x},{y},{z}=<chunk not generated>'); continue
      s=secs.get(y>>4)
      print(f'{x},{y},{z}=' + (block(s,x,y,z) if s and 'block_states' in s else 'air?'))
