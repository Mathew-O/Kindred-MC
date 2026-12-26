import glob,re,sys
from ey import errands
from rod import *
from gate import clock
for c in ('c13','c14'):
    rows=[]
    for f in sorted(glob.glob(c+'/con/*')):
        L=load(f); tk=clock(L)
        for o in errands(f):
            if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
            a=o['pos'][0][1]; w=o['w']; fs=None
            for t,p,q in o['pos']:
                if re.search(r'Approach (pig|cow|sheep|chicken|rabbit|mooshroom)|Hunt |saw game',q): fs=(t-o['t0'],round(d3(p,a)),re.sub(r'.* - ','',q)[:34]); break
            got=None
            for i in range(o['i0'],min(len(L),o['i1']+4000)):
                if tk(i)>o['t1']+1200: break
                m=re.search(w+r' picked up \d+ minecraft:(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|rotten_flesh|cooked_\w+|carrot|potato|sweet_berries)\b',L[i])
                if m: got=(tk(i)-o['t0'],m[1]); break
            far=max(d3(p,a) for _,p,_ in o['pos'])
            rows.append((o['seed'],w,o['t0'],re.sub(':.*','',o['end']),fs,got,round(far),o['t1']-o['t0']))
    print('##',c); 
    known=[r for r in rows if r[4] and r[4][0]<=100]; found=[r for r in rows if r[4] and r[4][0]>100]; none=[r for r in rows if not r[4]]
    for n,X in(('known within 100 ticks',known),('found later',found),('none',none)): print(n,len(X),Counter(r[3] for r in X))
    print('found later: ticks, blocks at first sight'); [print('  ',r) for r in found]
    print('none but ate'); [print('  ',r) for r in none if r[3] in('ate','got meat')]
