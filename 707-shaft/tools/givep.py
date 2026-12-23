"""python3 tools/givep.py PLAYER.dat ITEM N : one stack in the first free slot of a saved player (staging only); prints what it carries."""
import sys,gzip,struct,io
b=gzip.open(sys.argv[1]).read(); f=io.BytesIO(b)
def u(c): return struct.unpack('>'+c,f.read(struct.calcsize('>'+c)))[0]
def s(): return f.read(u('H'))
def v(t):
    if t in(1,2,3,4,5,6): return u(' bhiqfd'[t])
    if t==7: return f.read(u('i'))
    if t==8: return s()
    if t==9: k=u('b'); return (k,[v(k) for _ in range(u('i'))])
    if t==10:
        d=[]
        while (k:=u('b')): n=s(); d.append([k,n,v(k)])
        return d
    if t in(11,12): n=u('i'); return f.read(n*(4 if t==11 else 8))
o=io.BytesIO()
def p(c,x): o.write(struct.pack('>'+c,x))
def ws(x): p('H',len(x)); o.write(x)
def w(t,x):
    if t in(1,2,3,4,5,6): p(' bhiqfd'[t],x)
    elif t==7: p('i',len(x)); o.write(x)
    elif t==8: ws(x)
    elif t==9:
        p('b',x[0]); p('i',len(x[1])); [w(x[0],y) for y in x[1]]
    elif t==10:
        for k,n,y in x: p('b',k); ws(n); w(k,y)
        p('b',0)
    else: p('i',len(x)//(4 if t==11 else 8)); o.write(x)
t=u('b'); n=s(); r=v(t); p('b',t); ws(n); w(t,r); assert o.getvalue()==b,'not the same back'
inv=[e for e in r if e[1]==b'Inventory'][0]; D=[{k[1]:k[2] for k in i} for i in inv[2][1]]
print([(d[b'Slot'],d[b'id'].decode(),d.get(b'count')) for d in D]); print({e[1].decode():e[2] for e in r if e[1] in(b'foodLevel',b'Health')})
if len(sys.argv)>2:
    free=min(set(range(36))-{d[b'Slot'] for d in D}); inv[2]=(10,inv[2][1]+[[[1,b'Slot',free],[8,b'id',sys.argv[2].encode()],[3,b'count',int(sys.argv[3])]]])
    for e in r:
        if e[1]==b'foodLevel': e[2]=20
    o=io.BytesIO(); p('b',t); ws(n); w(t,r); gzip.open(sys.argv[1],'wb').write(o.getvalue()); print('gave in slot',free)
