import glob,re,statistics as S
from ey import errands
from rod import *
from gate import clock
AN=r'(?:Approach|Hunt) (pig|cow|sheep|chicken|rabbit)'
MEAT=dict(pig='porkchop',cow='beef',sheep='mutton',chicken='chicken',rabbit='rabbit')
# encounters: runs of Approach/Hunt goals of a kind within 600 ticks and 32 blocks; meat taken in it or within 400 ticks
tot=Counter(); A=[]; 
for f in sorted(glob.glob('c14/con/*')):
    L=load(f); tk=clock(L); E={w:[] for w in('Kindred','Echo','Sol')}
    for i,l in enumerate(L):
        m=re.search(P+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
        if m and (a:=re.search(AN,m[5])):
            p=tuple(map(int,m.groups()[1:4])); e=E[m[1]]; t=tk(i)
            if e and e[-1]['k']==a[1] and t-e[-1]['t1']<=600: e[-1].update(t1=t,p=p)
            else: e.append(dict(k=a[1],t0=t,t1=t,p=p,meat=0))
            continue
        m=re.search(P+r' picked up (\d+) minecraft:(porkchop|beef|mutton|chicken|rabbit)\b',l)
        if m:
            t=tk(i)
            for x in reversed(E[m[1]]):
                if t-x['t1']>400: break
                if MEAT[x['k']]==m[3]: x['meat']+=int(m[2]); break
    for w in E: tot['enc']+=len(E[w]); tot['no meat']+=sum(not x['meat'] for x in E[w])
    for o in errands(f):
        if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
        a=o['pos'][0][1]; fl=lambda p:((p[0]-a[0])**2+(p[2]-a[2])**2)**.5
        q=[x for x in E[o['w']] if x['t1']<o['t0'] and fl(x['p'])<=200]; miss=[x for x in q if not x['meat']]
        team=[x for u in E for x in E[u] if x['t1']<o['t0'] and fl(x['p'])<=200 and not x['meat']]
        A.append((len(q),len(miss),min((round(fl(x['p'])) for x in miss),default=None),min((o['t0']-x['t1'] for x in miss),default=None),len(team),o['end'],len({(round(x['p'][0]/48),round(x['p'][2]/48)) for x in q})))
print(dict(tot)); print('errands with an earlier meeting within 200 that gave no meat:',sum(x[1]>0 for x in A),'of',len(A),'nearest median',S.median(x[2] for x in A if x[2] is not None),'latest ago median',S.median(x[3] for x in A if x[3] is not None))
print(' a teammate or itself:',sum(x[4]>0 for x in A)); print('meetings within 200 before, median',S.median(x[0] for x in A),'places',S.median(x[6] for x in A)); print('died with one:',sum(x[1]>0 for x in A if x[5]=='died'))
# of the 26 that found an animal: was it near an earlier meeting?
R=[]
for f in sorted(glob.glob('c14/con/*')):
    L=load(f); tk=clock(L); SI={}
    for i,l in enumerate(L):
        m=re.search(P+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
        if m and re.search(AN,m[5]): SI.setdefault(m[1],[]).append((tk(i),tuple(map(int,m.groups()[1:4]))))
    for o in errands(f):
        if (o['since'] is not None and o['since']<=60): continue
        fs=next(((t,p) for t,p,q in o['pos'] if re.search(r'Approach (pig|cow|sheep|chicken|rabbit)|saw game',q)),None)
        if not fs: continue
        old=[p for t,p in SI.get(o['w'],[]) if t<o['t0']]; R.append(round(min((((p[0]-fs[1][0])**2+(p[2]-fs[1][2])**2)**.5 for p in old),default=9999)))
print('where the 26 found theirs, blocks to the nearest place it had met one before:',sorted(R))
