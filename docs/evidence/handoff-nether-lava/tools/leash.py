import re,gzip,collections
SRC={'303':('e40c10/c303.gz',None),'202':('e40c12/e40c12-6927f5d-202-console.txt.gz',None)}
for f,p in (('e40c10/c303.gz','Kindred'),('e40c10/c303.gz','Sol'),('e40c12/e40c12-6927f5d-202-console.txt.gz','Kindred')):
    F=None;prev=None;print('==',f,p);rows=[]
    for l in gzip.open(f,'rt',errors='replace'):
        if 'Remembered:' in l and p in l: print(l[:160])
        m=re.search(p+r' sees a fortress at (-?\d+), (-?\d+), (-?\d+)',l) or re.search(p+r' fortress at (-?\d+), (-?\d+), (-?\d+):',l)
        if m:
            n=tuple(map(int,m.groups()))
            if n!=F: F=n; print(l[1:9],'fortress',F)
        m=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): End: (.*)',l)
        if m and F:
            q=tuple(map(int,m.groups()[:3]));d=sum((a-b)**2 for a,b in zip(q,F))**.5
            rows.append((l[1:9],q,d,m[4][:95]))
    c=collections.Counter()
    ret=[]
    was=False
    for t,q,d,g in rows:
        if 'Look for blazes about' not in g: continue
        kind=re.sub(r'(: ).*','',g.split(' - ')[1]);kind=re.sub('north|south|east|west','*',kind)
        inn=d<=24
        if inn: c[kind]+=1
        elif was: ret.append((t,q,round(d,1),kind))
        was=inn
    print('inside steps',c.most_common(20)); print('crossed 24 outward',len(ret),ret[:40])
    ds=[(round(d,1),t,q) for t,q,d,g in rows if 'Look for blazes' in g and d<=60]
    k=[r for r in rows if r[2]<=24]
    if k: print('first in',k[0],'last in',k[-1],'nearest',min(k,key=lambda r:r[2]))
