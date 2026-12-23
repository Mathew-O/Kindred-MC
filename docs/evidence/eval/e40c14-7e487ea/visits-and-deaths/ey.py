"""Every "hurt and out of food" errand in the Overworld: how it began, what it met, how it ended. ey.py <console>... [--all]"""
import sys,glob,os
from gate import clock
from rod import *
ALL='--all' in sys.argv; fs=[a for a in sys.argv[1:] if not a.startswith('--')]
MEAT=r'beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|carrot|potato|melon|berries|stew|pie|cookie|kelp'
def errands(f):
    L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]; out=[]
    G={w:[] for w in('Kindred','Echo','Sol')}
    E={w:[] for w in G}
    for i,l in enumerate(L):
        m=re.search(P+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
        if m: G[m[1]].append((i,tuple(map(int,m.groups()[1:4])),m[5])); continue
        for w in G:
            if w in l and re.search(w+r'( died at| respawned at| picked up \d+ minecraft:('+MEAT+r')| native_eat COMPLETED| fight starts| fight ends)|bag:|in the bag:|'+w+r' steps through',l): E[w].append((i,l))
    for w in G:
        g=G[w]; k=0; spells=[]; cur=None
        for (i,p,q) in g:
            t=tk(i)
            if 'hurt and out of food' in q:
                if cur and (t-cur['t1']<=1200) and not any(cur['i1']<j<i and (w+' respawned' in l) for j,l in E[w]): cur['i1']=i;cur['t1']=t;cur['pos'].append((t,p,q));continue
                cur=dict(seed=s,w=w,i0=i,i1=i,t0=t,t1=t,pos=[(t,p,q)]); spells.append(cur)
        for c in spells:
            after=[(j,l) for j,l in E[w] if j>=c['i0'] and tk(j)<=c['t1']+1200]
            dead=next((j for j,l in after if w+' died at' in l),None)
            eat=next((j for j,l in after if 'native_eat COMPLETED' in l and (dead is None or j<dead)),None)
            meat=next((j for j,l in after if 'picked up' in l and (dead is None or j<dead)),None)
            c['end']='died' if dead else 'ate' if eat else 'got meat' if meat else None
            if dead and (eat or meat): c['end']='died'; c['fed']=True
            if c['end'] is None:
                nx=next(((tk(i),q) for i,p,q in g if i>c['i1'] and 'fight back' not in q),None)
                c['end']='run ended' if nx is None else 'dusk' if re.search('night|daylight|shelter|bed',nx[1]) else 'left: '+re.sub(r'-?\d+','#',re.sub(r'^End: ','',nx[1]))[:46]
            c['dline']=L[dead] if dead else ''; c['dt']=(tk(dead)-c['t0']) if dead else None
            prev=[(j,l) for j,l in E[w] if j<c['i0']]
            ld=next((j for j,l in reversed(prev) if ' died at' in l),None); c['since']=c['t0']-tk(ld) if ld else None
            hf=None
            for j,l in reversed(prev):
                m=re.search(r'fight (?:starts|ends).*?health ([\d.]+), food (\d+).*?armour (\d+), weapon (\w+)',l)
                if m: hf=(float(m[1]),int(m[2]),int(m[3]),m[4],c['t0']-tk(j)); break
                if w+' respawned' in l: break
            c['hf']=hf
            c['saw']=any(re.search(r'Approach (pig|cow|sheep|chicken|rabbit|mooshroom)|Hunt |saw game',q) for _,_,q in c['pos'])
            c['fish']=any('ish' in q for _,_,q in c['pos'])
            a,b=c['pos'][0][1],c['pos'][-1][1]; c['far']=max(d3(a,p) for _,p,_ in c['pos']); c['y0']=a[1]
            mates=[]
            for o in G:
                if o==w: continue
                x=[(i,p) for i,p,q in G[o] if i<=c['i0']]
                if x:
                    bag=next((int(m[1]) for j,l in reversed(E[o]) if j<=c['i0'] and (m:=re.search(r'bag: (\d+) points',l))),None)
                    mates.append((round(d3(x[-1][1],a)),bag))
            c['mates']=mates; c['tod']=c['t0']%24000; out.append(c)
    return out
if __name__=='__main__':
    O=[]
    for f in fs: O+=errands(f)
    import statistics as S
    print(len(O),'errands',Counter(re.sub(r':.*','',c['end']) for c in O).most_common())
    print('len median',S.median(c['t1']-c['t0'] for c in O),'far median',S.median(c['far'] for c in O))
    if ALL:
        for c in O: print(c['seed'],c['w'],c['t0'],'len',c['t1']-c['t0'],'y0',c['y0'],'far',round(c['far']),'saw' if c['saw'] else '-','fish' if c['fish'] else '-','tod',c['tod'],'since',c['since'],'hf',c['hf'],'mates',c['mates'],'|',c['end'],'fed first' if c.get('fed') else '')
