from goes import *
def cause(K):
    ks=' '.join(k for k,v in K.items() if v>=3)
    if 'Seal the shelter' in ks: return 'its night shelter sealed'
    if 'Hole up' in ks: return 'hole up'
    if 'fill' in ks or 'a level' in ks: return 'fills under water (gv)'
    if 'make a way elsewhere' in ks and 'dig toward' in ks: return 'tunnel and made way'
    if 'climb away' in ks and 'dig toward' in ks: return 'tunnel and climb away'
    return 'climb away and landing'
T=collections.defaultdict(lambda:[0,0]);C=collections.defaultdict(lambda:[0,0])
for x in sp:
    P=x['P'];c=cause(x['h'][4]); T[c][0]+=1;T[c][1]+=x['by']; C[c,x['w'][0]][0]+=1;C[c,x['w'][0]][1]+=x['by']
    b=[(x['s']-t,w) for t,w in P['mv'] if t<=x['s']+50][-1:]
    nx=[(t-x['e'],k[:44]) for t,q,k,_ in P['g'] if t>x['e']][:1]; mvend=next((t-x['s'] for t,q,k,_ in P['g'] if t>x['e'] and not MV.search(k)),None)
    st=[t-x['e'] for t,w in P['mv'] if w=='dog' and t>x['e']][:1]
    again=sum(1 for y in sp if y['w']==x['w'] and y is not x and 0<y['s']-x['e']<=12000)
    print(*x['w'],x['s'],c,'| begun',b,'before; lasted',x['e']-x['s'],'| then',nx,'plan step at',mvend,'| next stuck',st,'again',again)
for k,v in sorted(T.items(),key=lambda z:-z[1][1]): print(k,v[0],round(v[1]/1200,1),{b:(n,round(m/1200,1)) for (c,b),(n,m) in C.items() if c==k})
