"""shut.py GAMES BATCH: the walks a known way ended at "no walk to it" for: how much ground the walk's own search saw (its line "No route from ... expanded N")"""
import re,glob,sys,collections
sys.dont_write_bytecode=True; sys.path.insert(0,__file__.rsplit('/',1)[0]+'/../f25c6k50')
from facts import read
C=collections.Counter()
for f in sorted(glob.glob(f'{sys.argv[1]}/{sys.argv[2]}/*/*/console.txt')):
    s=f.split('/')[-2]; L,tick=read(f)
    for i,x in enumerate(L):
        m=re.match(r'F-25c6k50: (\w+) at (.*?): its own way to its portal ends, no walk to it at (.*?) \(',x)
        if not m: continue
        n=None
        for j in range(i,max(0,i-6000),-1):
            q=re.match(r'No route from (.*?) \(.*toward (.*?) \(expanded (\d+),',L[j])
            if q and tick(i)-tick(j)<120 and q[2]==m[3]: n=int(q[3]); break
        k='?' if n is None else 'shut in, 400 cells or fewer' if n<=400 else 'the search ran out at 6,000' if n>=6000 else 'all the ground searched'
        C[k]+=1; print(s,m[1],round(tick(i)),'at',m[2],'to',m[3],'|',n,k)
print(C)
