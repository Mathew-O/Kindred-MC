import re,sys,collections
sys.path.insert(0,sys.argv[1]); from sel import sel; from tl import load
D=sys.argv[1]
G=re.compile(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
END=re.compile(r'native_(\w+) (COMPLETED|CANCELLED|BLOCKED)[^\[]*\[(.*)\]')
# For every player-night: how it was spent. A "walk on" is a stretch of dig-in goals, no dig-in step ended in it, over 8 blocks along, ended by another walk.
tot=collections.Counter(); perdeath={}
for f,d in (('main-t72c','t'),('e40c14','e')):
    dead={(r['seed'],r['player'],int(r['tick'])) for r,_ in sel(D,f)}
    for s in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        L,tick=load(D,d,s)
        for p in ('Kindred','Sol','Echo'):
            nights={}; run=None; prev=None; last_t=None
            for i,l in enumerate(L):
                if not l.startswith(p+' ') : continue
                t=tick(i); tod=t%24000; nk=t//24000
                N=nights.setdefault(nk,dict(flips=0,walk=0,walks=[],closed=False,wait=0,died=None,hurt=0,dig=0,t0=None))
                if ' died at ' in l:
                    m=re.search(r'tick (\d+), (\w+), ([\w ]+),',l); 
                    if m[2]=='night': N['died']=(int(m[1]),m[3])
                    run=None;prev=None;continue
                night=12500<=tod<=23400
                if not night: run=None;prev=None;continue
                g=G.match(l[len(p)+1:])
                if g:
                    x,y,z=map(int,g.groups()[:3]); lab=g[4]; k='N' if 'shelter for the night' in lab else 'F' if re.search('fight back|outmatched',lab) else 'w'
                    if k=='N':
                        N['dig']+=1
                        if run is None: run=[x,z,t,x,z]
                        else: run[3],run[4]=x,z
                    if prev and prev!=k and {prev,k}=={'N','w'}: N['flips']+=1
                    if k!='N': run=None
                    prev=k
                e=END.match(l[len(p)+1:])
                if e:
                    if 'for the night' in e[3] or 'Dig in' in e[3]: run=None
                    elif e[1]=='goto' and run:
                        dist=max(abs(run[3]-run[0]),abs(run[4]-run[1]))
                        if dist>8: N['walk']+=1;N['walks'].append((t-run[2],dist,e[3][:40]))
                        run=None
            for nk,N in nights.items():
                if not N['dig']: tot[d,'nights without a dig-in goal']+=1; continue
                tot[d,'nights with']+=1; dd=bool(N['died'])
                tot[d,'with, died that night']+=dd
                for key,c in (('flips>=6',N['flips']>=6),('walked on',N['walk']>0),('either',N['flips']>=6 or N['walk']>0)):
                    if c: tot[d,key]+=1; tot[d,key+' and died']+=dd
                for x in dead:
                    if x[0]==s and x[1]==p and N['died'] and N['died'][0]==x[2]: print(d,s,p,x[2],N['died'][1],'flips',N['flips'],'digs',N['dig'],'walked on',N['walks'][:4])
for k in sorted(tot): print(k,tot[k])
