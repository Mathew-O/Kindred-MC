import re,sys,glob,collections
d,tag=sys.argv[1:3]
for f in sorted(glob.glob(d+'/corpus-run-*/results-?.log')):
    L=open(f,errors='replace').read().split('\n'); t=lambda l:(lambda m:int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None)(re.match(r'\[(\d\d):(\d\d):(\d\d)\]',l))
    pl=[]
    for l in L:
        m=re.search(r'Corpus scene (\S+) placed at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: pl.append((m[1],int(m[2]),int(m[4])))
    k=[l for l in L if tag in l]; who=collections.Counter(); last=collections.defaultdict(list)
    dead={}
    for l in L:
        m=re.search(r'\b(R[0-9a-f]+_\d) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick',l)
        if m: dead[m[1]]=(t(l),m[5])
    print('==',f[-13:],'lines',len(k))
    for l in k:
        m=re.search(r'(R[0-9a-f]+_\d)',l)
        if m: who[m[1]]+=1; last[m[1]].append((t(l),l))
    for p,n in who.items():
        l=last[p][-1][1]; c=[l2 for l2 in L if p in l2 and re.search(r'(?:goal )?at -?\d+,? -?\d+,? -?\d+',l2)][:1]
        s='?'
        if c:
            q=re.search(r'at (-?\d+),? (-?\d+),? (-?\d+)',c[0]); s=min(pl,key=lambda a:abs(a[1]-int(q[1]))+abs(a[2]-int(q[3])))[0]
        x=dead.get(p); print('  ',p,n,s,'| died %d s after its last line: %s'%(x[0]-last[p][-1][0],x[1]) if x else '| lived','|',last[p][0][1][44:270])
