import glob,re,json
from ey import errands
from rod import *
from gate import clock
for f in sorted(glob.glob('c14/con/*')):
    L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]
    for o in errands(f):
        if o['end']!='died' or (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
        w=o['w']; y1=o['pos'][-1][1][1]
        if 'Climb' not in o['pos'][-1][2] or y1>=50: continue
        dead=next(i for i in range(o['i0'],len(L)) if f'{w} died at' in L[i])
        hp=[]; cave=0; own=0; lab=Counter()
        for i in range(o['i0'],dead):
            l=L[i]
            if w not in l: continue
            m=re.search(r'COMPLETED \[Climb toward the surface for food: (.*?)\]',l)
            if m: k=re.sub(r' -?\d.*','',m[1]); lab[k]+=1
        T=int(re.search(r'tick (\d+)',L[dead])[1]); 
        print('=====',s,w,T,'start Y',o['y0'],'end Y',y1,'ticks',o['dt'],'|',re.search(r': \w+ (.*?) \(tick',L[dead])[1],'|',dict(lab)); prev=None
        P_=[l for l in L[dead-1500:dead] if w in l and not re.search('asked again|memory forgotten|record written|picked up|served from',l)][-26:]
        for l in P_:
            q=re.sub(r'^\[([^]]*)\] \[[^]]*\]: ',r'\1 ',l)[:172]; q=q.replace('hurt and out of food - ','HOF ').replace('Climb toward the surface for food','CLIMB')
            if q[9:]!=prev: print('  ',q)
            prev=q[9:]
