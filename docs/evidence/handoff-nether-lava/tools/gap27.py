import re,glob
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
import collections
D={}
for f in sorted(glob.glob(S+'e27[bm]_*.log')):
    t=open(f,errors='replace').read()
    p=[tuple(map(int,m)) for m in re.findall(r'Ra97511_1 goal at (-?\d+) (-?\d+) (-?\d+):',t)]
    if not p: continue
    D[f[len(S):-4]]=(p, 'fail' if 'exit 1' in t[-40:] else 'pass', [tuple(map(int,m)) for m in re.findall(r'by a deep drop, (-?\d+), (-?\d+), (-?\d+) to',t)])
for k,(p,r,j) in D.items():
    o=p[0]; print(k,r,'first goal',o,'jump rel',[tuple(a-b for a,b in zip(x,o)) for x in j],'n goals',len(p))
rel=set(tuple(a-b for a,b in zip(x,D[k][0][0])) for k in D for x in D[k][2])
for c in rel:
    print('cell',c)
    for k,(p,r,j) in D.items():
        o=p[0]; q=[tuple(a-b for a,b in zip(x,o)) for x in p]
        n=sum(abs(x[0]-c[0])<=3 and abs(x[1]-c[1])<=2 and abs(x[2]-c[2])<=3 for x in q)
        print('   ',k,r,n,end=';')
    print()
