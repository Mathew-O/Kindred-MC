import pickle,re,collections,bisect
from meet_f import *
M=pickle.load(open('meet.pkl','rb'))
def state(K,t):
    a=6;w=5
    for k in K:
        if k[0]>t+200: break
        if k[1] is not None:a=k[1]
        if k[2] is not None:w=k[2]
    return a,w
def hp(H,t):
    v=None
    for k in H:
        if k[0]>t: break
        v=k[1]
    return v if v is not None else H[0][1]
R=[]
for m in M:
    g=m['g']; rec=[(x[0],x[3]) for x in g if x[3]]; act=None; un=False
    for x in g:
        t,d,vis,cs=x
        if not vis or not 3.5<d<=8: continue
        if m['death'] and t>m['death'][0]: break
        if cs:
            grp=[(c[3],c[4]) for c in cs if c[1] and c[0]<=d+4]
        else:
            nx=next((r for r in rec if t<=r[0]<=t+600),None)
            pv=[r for r in rec if t-60<=r[0]<=t]
            r=pv[-1] if pv else nx
            if r is None: 
                un=True; continue
            c=min(r[1]); grp=[(c[3],c[4] if pv else c[3]**2)]
        a,w=state(m['K'],t); h=hp(m['H'],t)
        if lost(h,a,w,grp): act=(t,d,h,grp,a,w); break
    end=m['death'][0] if m['death'] else m['z']+100
    H=[k for k in m['H'] if (act[0] if act else m['a'])<=k[0]<=end]
    t10=next((k[0] for k in H if k[1]<=10),None)
    h0=act[2] if act else None
    first=None
    if act:
        v=h0
        for k in H:
            if k[1]<v-1.5: first=k[0]; break
            v=k[1]
    m.update(act=act,un=un,t10=t10,first=first,rmin=min([k[1] for k in H],default=None)); R.append(m)
pickle.dump(R,open('meet2.pkl','wb'))
if __name__=='__main__':
    for m in R:
        a=m['act']; T=m['death'][0] if m['death'] else None
        print(m['b'],m['s'],m['p'],m['a'],'len',m['z']-m['a'],'sizes',sorted(m['sizes'].values(),reverse=True)[:6],'min',m['hmin'] and round(m['hmin'],1),'DEAD '+str(T)+' '+m['death'][1][:40] if T else 'lived','| act', (a[0]-(T or a[0]),round(a[1],1),'hp',round(a[2],1),a[3][:3]) if a else ('unknown size' if m['un'] else 'never'),'| to 10:',m['t10']-a[0] if a and m['t10'] else None,'first blow',m['first']-a[0] if a and m['first'] else None)
