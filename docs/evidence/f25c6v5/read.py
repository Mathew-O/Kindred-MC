import re,sys,glob,collections
def rd(f):
    T={};V=collections.defaultdict(list);H=collections.Counter();D={}
    for l in open(f,errors='replace'):
        m=re.search(r'V5TRIAL (\w+): from ([-\d, ]+), (\d+) ticks, ([\w ]+), (\d+) out at the end, (\d+) at',l)
        if m: T[m[1]]=(int(m[3]),m[4],int(m[5]),int(m[6]))
        m=re.search(r'V4\|(\w+)\|(\d+)\|(\d)\|(\w+)\|(\w+)\|',l)
        if m: V[m[1]].append((int(m[2]),int(m[3]),m[5]))
        m=re.search(r'F-25c6v5: (\w+) in the air',l)
        if m: H[m[1]]+=1
        m=re.search(r'(\w+) died at .{0,160}',l)
        if m: D[m[1]]=m[0][:150]
    out={}
    for n in set(T)|set(V):
        P=collections.defaultdict(list)
        for t,k,a in V[n]: P[t].append((k,a))
        boxed=sum(len(p)>=3 for p in P.values()); real=[p for p in P.values() if len(p)<3 and any(k==0 for k,_ in p)]
        out[n]=dict(t=T.get(n),real=len(real),air=sum(dict((k,a) for k,a in p)[0]=='true' for p in real),boxed=boxed,held=H[n],died=D.get(n))
    return out
if __name__=='__main__':
    m,c=rd(sys.argv[1]),rd(sys.argv[2])
    for n in 'Vara Vero Vidar Vilma Vonn Vala Vesk Vim'.split():
        for k,o in (('main',m),('chg ',c)):
            x=o.get(n); print(n,k,x and x['t'],x and f"real turns {x['real']} (air {x['air']}), shut-in passes {x['boxed']}, held {x['held']}",x and x['died'] or '')
