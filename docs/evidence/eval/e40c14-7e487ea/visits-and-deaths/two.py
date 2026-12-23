import sys
from gate import clock
from rod import *
from dth import deaths
NEW=r'F-25c6p1|F-25c6j7|F-25c6n8|F-25c6k10|F-25c4ej|F-25c6k11|F-25c6j6|F-25c6k6|F-25c6k5|F-25c6p2|E-07e5|F-25c6k4b'
for c,b in (('c13','e40c13-2fc0e75'),('c14','e40c14-7e487ea')):
  for s in ('404','606'):
    f=f'{c}/con/{b}-{s}-console.txt'; L,vs,D=deaths(f); tk=clock(L); print('#####',c,s,len(D),'deaths,',len(vs),'visits')
    for d in D:
        w=d['w']; i=d['i']; a=i; hurt=None; cnt=Counter(); sp=None; goals=[]; full=None
        while a>0 and not (w in L[a] and f'{w} respawned at' in L[a]): a-=1
        lo=max(a,0)
        for j in range(i,lo,-1):
            if w not in L[j]: continue
            t=d['t']-tk(j)
            if t>2400: break
            for m in re.findall(NEW,L[j]): cnt[m]+=1
            m=re.search(w+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',L[j])
            if m:
                k=re.sub(r'-?\d+','#',re.sub(r' \(tried.*','',m[4])); k=re.sub('^End: ','',k)[:70]
                if not re.search('fight back|heal before',k) and k not in goals: goals.append(k)
            m=re.search(w+r' fight starts with (\w+): health ([\d.]+), food (\d+)',L[j])
            if m: full=(m[1],m[2],m[3],t)
        r=d['rest']; arm=re.search(r'armour (\d+)',r)[1]; sh='no' if 'no shield' in r else 'yes'
        print(d['t'],w,'NETHER' if d['neth'] else 'over',d['at'],d['msg'][:44],'| arm',arm,'sh',sh,'hold',re.search(r'holding (\w+)',r)[1],'| food',re.search(r'hunger (\d+)',r)[1],'| first fight in last 2400:',full,'| gap',d['gap'],'| life',d['t']-tk(lo),'| new',dict(cnt),'| goals',goals[:3])
