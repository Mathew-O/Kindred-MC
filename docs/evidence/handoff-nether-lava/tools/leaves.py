import re,sys,glob,os,collections,bisect
rows=[];
def load(f):
    L=[l for l in open(f,errors='replace')]
    A=[];last=-1
    for i,l in enumerate(L):
        m=re.search(r'(?:asked again at tick|\(tick) (\d+)',l)
        if m:
            t=int(m[1])
            if t>=last: A.append((i,t)); last=t
    return L,A
def tick(A,ix,i):
    k=bisect.bisect_right(ix,i)-1
    if k<0 or k+1>=len(A): return None
    (a,ta),(b,tb)=A[k],A[k+1]
    return ta+(tb-ta)*(i-a)/max(1,b-a), tb-ta
tot=collections.Counter()
for f in sys.argv[1:]:
    L,A=load(f); ix=[a for a,_ in A]; name=os.path.basename(f)
    ev=collections.defaultdict(list)
    for i,l in enumerate(L):
        m=re.search(r'(?:\]: |\(Kindred\) )(?:F-\S+: )?(\w+) (.*)',l)
        if not m: continue
        p,r=m[1],m[2]; t=tick(A,ix,i)
        if t is None: continue
        c=re.search(r'native_place COMPLETED \[Take cover from (\w+)\]',r)
        g=re.search(r'^goal at .*?: (.*)',r)
        if c: ev[p].append((t[0],t[1],'cover',c[1],i))
        elif g:
            b=re.search(r'Back off from (\w+)',g[1]); ev[p].append((t[0],t[1],'back' if b else 'goal',b[1] if b else g[1][-60:],i))
        h=re.search(r'hurt fast: ([\d.]+) in (\d+) ticks.*?by (.*?); health ([\d.]+)',r)
        if h: ev[p].append((t[0],t[1],'hurt',h[3]+' ->'+h[4],i))
        if r.startswith('died at'): ev[p].append((t[0],t[1],'died',r[:150],i))
    for p,E in ev.items():
        n=0
        while n<len(E):
            if E[n][2]!='cover': n+=1; continue
            j=n
            while j+1<len(E) and E[j+1][2]=='cover' and E[j+1][3]==E[n][3] and E[j+1][0]-E[j][0]<=40: j+=1
            foe=E[n][3]; end=E[j][0]
            bk=next((e for e in E[j+1:] if e[2]=='back' and e[3]==foe and e[0]-end<=40),None)
            fr=bk[0] if bk else end
            harm=[e for e in E[j+1:] if e[2] in('hurt','died') and 0<=e[0]-fr<=100 and e[4]>(bk[4] if bk else E[j][4])]
            pre=[e for e in E[j+1:] if bk and e[2]=='hurt' and e[4]<bk[4]]
            rows.append((name,p,foe,round(end),bk and round(bk[0]-end),E[j][1],[ (e[2],round(e[0]-fr),e[3]) for e in harm],E[n][4]+1,len(pre)))
            n=j+1
T=collections.defaultdict(lambda:[0,0,0,0,0,0])
for r in rows:
    k='creeper' if r[2]=='creeper' else r[2]; x=T[k]; x[0]+=1
    d=any(h[0]=='died' for h in r[6]); u=bool(r[6])
    if r[4] is not None: x[1]+=1; x[2]+=u; x[3]+=d
    else: x[4]+=u; x[5]+=d
print('foe: covers | left within 40, of those harmed, died | not left: harmed, died')
for k,x in sorted(T.items(),key=lambda z:-z[1][0]): print(k,x)
for r in rows:
    if r[4] is not None: print(r)
