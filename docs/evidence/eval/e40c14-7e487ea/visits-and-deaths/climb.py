import glob,re
from ey import errands
from rod import *
from gate import clock
for f in sorted(glob.glob('c14/con/*')):
    L=load(f); tk=clock(L)
    for o in errands(f):
        if o['end']!='died' or (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
        w=o['w']; dead=next(i for i in range(o['i0'],len(L)) if f'{w} died at' in L[i])
        C=Counter(); seq=[]; fights=[]; first=None
        for t,p,q in o['pos']:
            k=re.sub(r'.*hurt and out of food - ','',re.sub(r' \(tried.*','',q)); k=re.sub(r'-?\d+, -?\d+, -?\d+','#',k); C[k[:58]]+=1
        for i in range(o['i0'],dead):
            m=re.search(w+r' fight starts with (\w+): health ([\d.]+)',L[i])
            if m: fights.append((m[1],float(m[2]),tk(i)-o['t0']))
            elif w in L[i] and re.search(r'fight back - |outmatched',L[i]) and ' goal at ' in L[i]:
                g=re.sub(r'.*(fight back|outmatched) - ','',L[i])[:30]
                if first is None: first=(g,tk(i)-o['t0'],re.search(r'goal at (\S+ \S+ \S+?):',L[i])[1])
        last=o['pos'][-1]; tag='CLIMB' if 'Climb' in last[2] else 'look'
        print(tag,o['seed'],w,'y',o['y0'],'->',last[1][1],'dt',o['dt'],'| last',re.sub(r'.*hurt and out of food - ','',last[2])[:52],'| first mob',first,'| fights',fights[-3:],'|',re.search(r': \w+ (.*?) \(tick',o['dline'])[1][-34:],'|',C.most_common(2))
