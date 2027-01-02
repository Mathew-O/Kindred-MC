# every fight begun with a wither skeleton in thirty games: health at start, how it ended, health lost, dead within 400 ticks
import re,glob,collections,statistics
from ep import load,SEEDS
R=[]
for b in('c18','c19','c20'):
    for s in SEEDS:
        L,tick=load(glob.glob(f'z{b}/{s}/*/console.txt')[0]); o={}
        dead=collections.defaultdict(list)
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) died at .*?: (.*?) \(tick (\d+)',l)
            if m: dead[m[1]].append((int(m[3]),m[2]))
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) fight starts with wither_skeleton: health ([\d.]+), food (\d+).*?armour (\d+), .*?mobs within 8 (\{.*?\}|none)',l)
            if m: o[m[1]]=(tick(i),float(m[2]),int(m[4]),m[5]); continue
            m=re.match(r'(Kindred|Sol|Echo) fight ends (\w+)(?: \((.*?)\))?: health ([\d.]+)',l)
            if m and m[1] in o:
                t,h,a,near=o.pop(m[1]); T=tick(i); d=[x for x in dead[m[1]] if t<=x[0]<=T+400]
                w=re.search(r'wither_skeleton=(\d+)',near); R.append((b,s,m[1],t,h,a,int(w[1]) if w else 0,m[2],(m[3] or '')[:40],float(m[4]),T-t,d[0] if d else None))
print(len(R),'fights;',collections.Counter(r[7]+' '+r[8] for r in R).most_common(8))
d=[r for r in R if r[-1]]; print('dead within 400 of its end:',len(d))
for r in d: print(r)
won=[r for r in R if r[7]=='COMPLETED']; print('won',len(won),'median loss',statistics.median(r[4]-r[9] for r in won),'ticks',statistics.median(r[10] for r in won))
for lo,hi in((0,8),(8,14),(14,18),(18,21)):
    q=[r for r in R if lo<=r[4]<hi]; print(f'start health {lo}-{hi}:',len(q),'fights',sum(1 for r in q if r[-1]),'dead')
for n in(0,1,2,3):
    q=[r for r in R if r[6]==n]; print('within 8:',n,len(q),'fights',sum(1 for r in q if r[-1]),'dead')
