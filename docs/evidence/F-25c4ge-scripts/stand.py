import re,sys
sys.path.insert(0,sys.argv[1]); from tl import load
# at every set-down refused for its own body, and at every loop of digging nothing: where it stood, and the cells asked for
for b in ('c72','c73','c74'):
  for s in ('101','202','20261030','303','505','606','8675309'):
    L,tick=load('../zom/d',b,s); at={};n={};lastloop={};room={};down={}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
        if not m: continue
        p,q=m[1],m[2]
        g=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',q)
        if g:
            at[p]=tuple(map(int,g.groups()[:3]))
            r=re.search(r'Room for its bed at (-?\d+), (-?\d+), (-?\d+)',g[4])
            if r: room.setdefault(p,[]).append((tick(i),tuple(map(int,r.groups()))))
            if 'Seal the' in g[4]: down[p]=g[4][-60:]
        if 'The bed was not set down' in q: print(b,s,p,tick(i),'BODY stands',at[p],'room dug lately',sorted({c for t,c in room.get(p,[]) if tick(i)-t<3000}),'|',re.search(r'in its cells .*?(?= \[)',q)[0])
        r=re.search(r'native_break refused: (.*?) \[Room for its bed at (-?\d+), (-?\d+), (-?\d+)',q)
        if r and r[1].startswith('Nothing solid'):
            k=(p,r[2],r[3],r[4]); n[k]=n.get(k,0)+1; lastloop[k]=(tick(i),at[p])
            if n[k]==1: first=(tick(i),at[p]); print(b,s,p,tick(i),'NOTHING at',k[1:],'stands',at[p],'room dug lately',sorted({c for t,c in room.get(p,[]) if tick(i)-t<3000}))
    for k,v in n.items(): print('     ',b,s,k,'refused',v,'until',lastloop[k])
