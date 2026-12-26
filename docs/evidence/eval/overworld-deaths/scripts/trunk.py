import re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
D=sys.argv[1]; T=collections.Counter()
for d in 'te':
    for s in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        L,tick=load(D,d,s)
        for p in ('Kindred','Sol','Echo'):
            N={};prev=None;pk=None
            for i,l in enumerate(L):
                if not l.startswith(p+' '): continue
                t=tick(i)
                if not 12500<=t%24000<=23400: prev=None;continue
                n=N.setdefault(t//24000,[0,0,0,0]); 
                if ': a log over its head' in l: n[2]+=1; n[3]+= 'under a trunk' in l
                m=re.search(r'goal at -?\d+ -?\d+ -?\d+: (.*)',l)
                if m:
                    k='N' if 'shelter for the night' in m[1] else 'F' if re.search('fight back|outmatched',m[1]) else 'w'
                    if k=='N': n[1]+=1
                    if prev and {prev,k}=={'N','w'}: n[0]+=1
                    prev=k
            for n in N.values():
                if not n[1]: continue
                g='6+ swaps' if n[0]>=6 else 'fewer'
                T[d,g,'nights']+=1; T[d,g,'a log overhead said']+=n[2]>0; T[d,g,'under a trunk said']+=n[3]>0
for k in sorted(T): print(k,T[k])
