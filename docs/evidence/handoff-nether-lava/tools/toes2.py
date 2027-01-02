import pickle,math,collections,ground
ground.G='/tmp/claude-0/s/972100221791/scratchpad/gen/toes/'
from ground import *
E,_=pickle.load(open('toes.pkl','rb')); W={}
def sol(w,x,y,z):
    b=w.get(x,y,z); return None if b is None else solid(b)
N=collections.Counter(); D=[]; used=0; skip=0
for b,s,p,g,o,F in E:
    w=W.setdefault(s,World(s)); gr=[r for r in F if r[4]]; ok=n=0
    for r in gr[::5]:
        y=math.floor(r[2]-0.01); c=[sol(w,math.floor(r[1]+a),y,math.floor(r[3]+e)) for a in(-.3,.3) for e in(-.3,.3)]
        if None in c: continue
        n+=1; ok+=any(c)
    if n<1 or ok/n<.6: skip+=1; N[b,'skipped']+=1; continue # not this ground: another world, or its own blocks
    N[b,'fights']+=1; prev=None; stood=False
    for i,r in enumerate(F):
        t,x,y,z,G,h,d,hit=r
        if not G: prev=None; continue
        N[b,'ground ticks']+=1
        fy=math.floor(y-0.01); cx,cz=math.floor(x),math.floor(z)
        here=[sol(w,cx,fy-k,cz) for k in range(0,5)]
        toes=here[0] is False and not any(here[1:4]) and any(sol(w,math.floor(x+a),fy,math.floor(z+e)) for a in(-.3,.3) for e in(-.3,.3))
        if toes:
            N[b,'toes ticks']+=1
            if not stood: N[b,'fights with it']+=1; stood=True
            if prev!='toes': N[b,'times']+=1; first=i; dec=d
            # does it go off from here: next frames in the air, down over 3.5, no hit in the last 3 ticks or then
            nx=F[i+1:i+40]
            if nx and not nx[0][4]:
                low=min(q[2] for q in nx); land=next((q for q in nx if q[4]),None)
                low=min(q[2] for q in (nx[:nx.index(land)+1] if land else nx))
                hits=any(q[7] for q in F[max(0,i-3):i+4]); up=max(q[2] for q in nx[:6])-y
                if low<y-3.5 or (land is None and low<y-1):
                    k='hit' if hits else 'hop' if up>.3 else 'walked'; N[b,'fell '+k]+=1; D.append((b,s,p,t,[round(v,2) for v in(x,y,z)],h,k,d,round(y-low,1),'landed' if land else 'frames end'))
            prev='toes'
        else: prev='on'
for k in ('zc18','zc19','zc20'): print(k,{q[1]:v for q,v in sorted(N.items()) if q[0]==k})
for d in D: print(d)
