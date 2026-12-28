"""Does a night slept through spare deaths? slept.py RUN ...   a RUN holds SEED/SEED/console.txt
A player-night: one player, dusk (12,542) to morning. Slept: any player of the three slept it through (that passes the night for all).
The clock as in F-25c4ge-scripts/nights.py. Deaths in the Overworld and in the Nether apart; by thirds of the night."""
from pathlib import Path
import sys,re,glob,collections
sys.dont_write_bytecode=True; sys.path[:0]=[str(Path(__file__).resolve().parent),str(Path(__file__).resolve().parents[1]/'eval'/'deaths-reached'/'scripts')]
from facts import read,NAMES
def days(L,tick):
    tries,end=[],tick(len(L)-1)
    for i,x in enumerate(L):
        m=re.match(r"(%s) native_sleep COMPLETED"%"|".join(NAMES),x)
        if m: tries.append([tick(i),m[1],0])
        m=re.match(r"(%s) .*COMPLETED \[Asleep in"%"|".join(NAMES),x)
        if m:
            q=next((t for t in reversed(tries) if t[1]==m[1] and tick(i)-t[0]<=160),None)
            if q: q[2]+=1
    S=sorted(t for t,_,n in tries if n>=4); zero=0; out=[]
    while zero+12542<=end:
        dusk,dawn=zero+12542,zero+23460
        s=next((t for t in S if dusk-600<=t<=dawn+50),None)
        stop=s+90 if s else dawn
        out.append((zero,dusk,min(stop,end),s is not None,stop<=end)); zero=s+90 if s else zero+24000
    return out,end
def games(runs):
    for r in runs:
        for f in sorted(glob.glob(r+'/*/*/console.txt')):
            L,tick=read(f); yield r,f.split('/')[-2],L,tick
if __name__=='__main__':
    T=collections.defaultdict(float); D=collections.Counter(); N=collections.Counter(); cause=collections.Counter(); dayT=collections.defaultdict(float); dayD=collections.Counter(); hist=collections.Counter(); ht=collections.Counter(); after=collections.Counter(); an=collections.Counter()
    PN=collections.Counter(); PD=collections.Counter()
    for r,s,L,tick in games(sys.argv[1:]):
        ns,end=days(L,tick)
        ev={p:[(0,'o')] for p in NAMES}; de=collections.defaultdict(list)
        for i,x in enumerate(L):
            m=re.match(r"(%s) steps through the portal from (\w+)"%"|".join(NAMES),x)
            if m: ev[m[1]].append((tick(i),'n' if m[2]=='overworld' else 'o'))
            m=re.match(r"(%s) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)"%"|".join(NAMES),x)
            if m:
                t=int(m[6]); dim=[d for u,d in ev[m[1]] if u<=t][-1]; de[m[1]].append((t,dim,m[5],m[7])); ev[m[1]].append((t,'o'))
        for p in NAMES:
            def where(t): return [d for u,d in ev[p] if u<=t][-1]
            for z,dusk,stop,sl,full in ns:
                k='slept' if sl else 'not'
                for t in range(dusk,stop,100): T[k,where(t)]+=100
                for t in range(z,min(dusk,end),100): dayT[where(t)]+=100
                w=where(dusk)
                if full: PN[k,w]+=1
                dd=[d for d in de[p] if dusk<=d[0]<stop]
                for t,dim,c,info in dd: D[k,dim]+=1; hist[k,dim,(t-dusk)//2000]+=1; cause[k,dim,re.sub(r'^\w+ (was )?','',c)[:26]]+=1
                for t in range(dusk,stop,100): 
                    if where(t)=='o': ht[k,(t-dusk)//2000]+=100
                if full and any(d[1]=='o' for d in dd) and w=='o': PD[k,w]+=1
                # the same span of clock for both: dusk to the third thousand of the next day
                nxt=(stop if sl else z+24000)+3000
                if full and nxt<=end and w=='o':
                    an[k]+=1; after[k]+=sum(1 for d in de[p] if dusk<=d[0]<nxt)
                for d in de[p]:
                    if z<=d[0]<dusk: dayD[d[1]]+=1
    for k in ('slept','not'):
        for d in 'on': print(k,{'o':'Overworld','n':'Nether'}[d],'player-hours %.1f deaths %d = %.2f an hour'%(T[k,d]/72000,D[k,d],D[k,d]/max(1e-9,T[k,d]/72000)))
        print('   player-nights begun above ground %d, with a death there before morning %d = %.1f%%'%(PN[k,'o'],PD[k,'o'],100*PD[k,'o']/max(1,PN[k,'o'])))
        print('   dusk to tick 3,000 of the next day: %d player-nights, %d deaths = %.3f each'%(an[k],after[k],after[k]/max(1,an[k])))
        print('   by 2,000 ticks from dusk, Overworld, deaths/hours:',[(hist[k,'o',b],round(ht[k,b]/72000,1)) for b in range(6)])
        print('   ',[(c[2],n) for c,n in cause.most_common(60) if c[0]==k and c[1]=='o'][:9])
    print('day',{d:(dayD[d],round(dayT[d]/72000,1),round(dayD[d]/(dayT[d]/72000),2)) for d in 'on'})
