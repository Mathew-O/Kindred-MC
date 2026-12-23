import glob,re,sys,statistics as S
from ey import errands
from rod import *
from gate import clock
ANI=r'Approach (pig|cow|sheep|chicken|rabbit|mooshroom)|Hunt |saw game'
for c in ('c13','c14'):
    B=[0,600,1200,2400,3600,6000,9000,14000]; H=Counter();T=Counter();D=Counter(); ph=Counter(); pt=Counter(); fd=[]; ft=[]; M=Counter(); n=0; dd=[]; DF=Counter(); TF=Counter(); HF=Counter(); fb=[0,32,64,96,128,192,999]
    for f in sorted(glob.glob(c+'/con/*')):
        L=load(f); tk=clock(L); vs=visits(f)
        BAG={w:[(i,int(m[1])) for i,l in enumerate(L) if w in l and (m:=re.search(w+r' food in the bag: (\d+) points',l))] for w in('Kindred','Echo','Sol')}
        for o in errands(f):
            if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
            n+=1; a=o['pos'][0][1]; end=o['end']; died=end=='died'
            fs=next((t-o['t0'] for t,p,q in o['pos'] if re.search(ANI,q)),None); fp=next((d3(p,a) for t,p,q in o['pos'] if re.search(ANI,q)),None)
            stop=fs if fs is not None else (o['dt'] if died else o['t1']-o['t0'])
            for lo,hi in zip(B,B[1:]):
                T[lo]+=max(0,min(stop,hi)-lo)
                if fs is not None and lo<=fs<hi: H[lo]+=1
                if fs is None and died and lo<=o['dt']<hi: D[lo]+=1
            if fs is not None: fd.append(fp); ft.append(fs)
            seq=o['pos']; far=0
            for (t,p,q),(t2,_,_) in zip(seq,seq[1:]+[(o['t1'],0,0)]):
                k='climb' if 'Climb' in q else 'look'; pt[k]+=min(t2-t,1200)
                if fs is None or t-o['t0']<fs:
                    d=d3(p,a); b=[x for x in fb if x<=d][-1]; TF[b]+=min(t2-t,1200)
            if fs is not None: HF[[x for x in fb if x<=fp][-1]]+=1
            if died:
                ph['climb' if 'Climb' in seq[-1][2] else 'look']+=1
                if fs is None: DF[[x for x in fb if x<=d3(seq[-1][1],a)][-1]]+=1
            best=0; bd=None
            if c=='c14':
                for w in BAG:
                    if w==o['w'] or any(v['who']==w and v['line']<=o['i0']<=v['endline'] for v in vs): continue
                    b=[x for x in BAG[w] if x[0]<=o['i0']]
                    if b and b[-1][1]>=4:
                        g=[p for i,p in [(j,tuple(map(int,re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+)',L[j]).groups()))) for j in range(max(0,o['i0']-4000),o['i0']) if re.search(w+r' goal at -?\d+',L[j])]]
                        if g:
                            q=round(d3(g[-1],a)); M['mate']+=0
                            if bd is None or q<bd: bd=q; best=b[-1][1]
                if bd is not None: dd.append((bd,best,'died' if died else re.sub(':.*','',end)))
    print('##',c,n,'errands. By time since setting out: hours looking, animals found, died with none found, per hour')
    for lo,hi in zip(B,B[1:]): print('  %5d-%5d  %.2f h  found %2d  died %2d   %.1f / %.1f an hour'%(lo,hi,T[lo]/72000,H[lo],D[lo],H[lo]*72000/max(1,T[lo]),D[lo]*72000/max(1,T[lo])))
    print('  by distance from the start: '); [print('   %3d+ %.2f h found %d died %d'%(b,TF[b]/72000,HF[b],DF[b])) for b in fb[:-1]]
    print('  first animal at ticks median',S.median(ft),'blocks',sorted(round(x) for x in fd)); print('  hours climbing %.1f looking %.1f'%(pt['climb']/72000,pt['look']/72000),'died',dict(ph))
    if dd: print('  a mate in the Overworld with 4+ points:',len(dd),'of',n,sorted(dd))
