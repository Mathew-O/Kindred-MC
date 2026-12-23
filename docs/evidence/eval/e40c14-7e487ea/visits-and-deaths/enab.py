import sys,glob
from gate import clock
from rod import *
M=r'F-25c6j7\)|F-25c6k5\)|F-25c6k6\)|F-25c6j6\)|F-25c6k4b\)|F-25c6k11\)|F-25c6k10\)'
tot=Counter(); by=Counter()
for f in sorted(glob.glob('c14/con/*')):
    L=load(f); tk=clock(L)
    for v in visits(f):
        w=v['who']; rep=any(re.search(w+' died at',l) for l in L[:v['line']]); c=Counter(); ex=[]
        for j in range(v['line'],0,-1):
            if w not in L[j]: continue
            if f'{w} respawned at' in L[j] or f'{w} steps through the portal from the_nether' in L[j]: break
            if v['tick']-tk(j)>12000: break
            for m in re.findall(M,L[j]):
                c[m[:-1]]+=1; ex.append(re.sub(r'.*INFO\]: ','',L[j])[:120])
        tot[rep]+=1
        for k in c: by[rep,k]+=1
        print(v['seed'],w,v['tick'],'after a death' if rep else 'first',dict(c),'|',ex[0] if ex else '')
print(tot,by)
