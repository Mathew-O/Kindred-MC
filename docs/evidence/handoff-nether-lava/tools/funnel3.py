import json,re,collections
exec(open('funnel2.py').read().split("known={}")[0])
known={}
def pos(l,p):
    g=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l); return g and (*map(int,g.groups()[:3]),g[4])
for v in V:
    L=load(v['batch'],v['seed']);p=v['p'];a,e=v['i'],v['end'][2];k=(v['batch'],v['seed'],p)
    F=v.get('F') or known.get(k)
    if v.get('F'): known[k]=v['F']
    start=v['ev'][0][2] if v['ev'] else a
    pts=[(i,)+pos(L[i],p) for i in range(a,e+1) if p in L[i] and pos(L[i],p)]
    # skip first points still overworld: use after first 'Fortress' or 'Blaze rods' goal
    np=[q for q in pts if re.search(r'End: (Fortress|Blaze)',q[4])]
    o=np[0] if np else None
    far=max(((q[1]-o[1])**2+(q[3]-o[3])**2)**.5 for q in np) if np else 0
    cells=len({(q[1]//16,q[3]//16) for q in np})
    r=f"{k} dur {v['end'][1]-v['t']} farthest {far:.0f} chunks {cells}"
    if F:
        s=[q for q in np if q[0]>=start]
        near=[q for q in s if (q[1]-F[0])**2+(q[2]-F[1])**2+(q[3]-F[2])**2<=24**2]
        r+=f" | sight->end {v['end'][1]-(v['ev'][0][1] if v['ev'] else v['t'])} | goals within 24: {len(near)}"
        if near:
            r+=f" from {L[near[0][0]][1:9]} to {L[near[-1][0]][1:9]} dy {min(q[2]-F[1] for q in near)}..{max(q[2]-F[1] for q in near)}"
        c=collections.Counter()
        for q in s:
            for w in('Make a way onto the fortress','Walk along the fortress','Walk to the fortress','Make a way to the fortress','blaze spawner','Close on the blaze','Fight blaze','for blazes - '):
                if w in q[4]: c[w]+=1
        r+=f" {dict(c)}"
    print(r)
