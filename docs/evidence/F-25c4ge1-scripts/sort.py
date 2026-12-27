"""What the holder did in each unslept night: waited in a shelter called sealed, worked on, or was driven out. sort.py RUN ..."""
from pathlib import Path
import sys,re,collections
sys.dont_write_bytecode=True; sys.path[:0]=[str(Path(__file__).resolve().parent),str(Path(__file__).resolve().parents[1]/'eval'/'deaths-reached'/'scripts')]
import kept
from slept import games
rows=[r for r in kept.table(sys.argv[1:]) if not r['slept']]; logs={(r,s):(L,tick) for r,s,L,tick in games(sys.argv[1:])}
C=collections.Counter(); M=collections.Counter(); geo=collections.Counter(); seen=set()
for r in rows:
    L,tick=logs[r['run'],r['s']]; p=r['p']; w=0; sealed=fight=down=lay=0; rooms=0; last=None; dug=0
    for i,x in enumerate(L):
        if p not in x[:60]: continue
        t=tick(i)
        if not r['first']-100<=t<=r['stop']: continue
        if re.match(p+r' native_wait COMPLETED \[Wait for daylight',x): w+=80
        if 'its shelter sealed for the night' in x: sealed+=1
        if 'fight back' in x and ' goal at ' in x: fight+=1
        if 'native_bed COMPLETED' in x: down+=1
        if 'native_sleep COMPLETED' in x: lay+=1
    left=r['stop']-r['first']; share=min(1,w/left)
    k='set it down later, not slept through' if down or lay else 'waited in its shelter' if share>=.6 else 'part waited, part worked' if share>=.2 else 'worked or fought on'
    C[r['why'],k]+=1; C['all',k]+=1
    q=[ (a,b) for t,a,b in r['lines'] if 'way in at' in b]; g=''
    if q:
        a,b=q[0]; v=list(map(int,re.search(r'at (-?\d+), (-?\d+), (-?\d+)',b).groups())); dy=v[1]-a[1]; h=abs(v[0]-a[0])+abs(v[2]-a[2]); g='%d along, %+d up'%(h,dy)
        if k=='waited in its shelter': geo[g]+=1
    died=[d[0] for d in r['died']]
    print(r['run'],r['s'],p,'n%d'%r['n'],'|',r['why'],'|',k,'%.2f'%share,'| sealed said',sealed,'fights',fight,'| y',r['at'][1],'|',g,'| died',died)
for k,v in sorted(C.items()): print(k,v)
print(geo)
