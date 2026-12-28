"""errands.py GAMES BATCH: F-25c6k50's mark. Each errand to a portal with a way known: ticks from its first dig there or its first way taken, whichever is first, to being through.
An errand ends with the crossing; a death does not end it. Portals within 3 of each other are one."""
import re,glob,sys,collections,statistics as st
sys.dont_write_bytecode=True; sys.path.insert(0,__file__.rsplit('/',1)[0]+'/../f25c6k50')
from facts import read
I=lambda s:tuple(int(v) for v in s.split(', '))
near=lambda a,b:sum((p-q)**2 for p,q in zip(a,b))<=9
R=[]
for f in sorted(glob.glob(f'{sys.argv[1]}/{sys.argv[2]}/*/*/console.txt')):
    s=f.split('/')[-2]; L,tick=read(f); known=collections.defaultdict(list); on={}
    for i,x in enumerate(L):
        m=re.match(r'F-25c6k50: (\w+) keeps the way it \w+ (?:by )?to its portal at (.*?): \d+ steps',x)
        if m: known[m[1]].append(I(m[2])); continue
        m=re.match(r'F-25c6k50: (\w+) at .*? takes the way it \w+ by to its portal at (.*?):',x) or re.match(r'(\w+) dig down to the portal: begun at .*?, the portal at (-?\d+, -?\d+, -?\d+)',x)
        if m and m[1] not in on and any(near(I(m[2]),k) for k in known[m[1]]): on[m[1]]=(tick(i),'way' if x.startswith('F-') else 'dig',m[2]); continue
        m=re.match(r'(\w+) steps through the portal from overworld',x)
        if m and m[1] in on: t=on.pop(m[1]); R.append((tick(i)-t[0],s,m[1])+t)
    for p,t in on.items(): R.append((None,s,p)+t)
for r in R: print(*r)
d=sorted(r[0] for r in R if r[0] is not None); n=len(R); a=sorted([r[0] if r[0] is not None else 10**9 for r in R])
print('errands',n,'through',len(d),'never',n-len(d),'| median of those through',st.median(d),'| with the never as longest',st.median(a))
