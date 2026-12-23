"""Sol past the shaft's foot: ticks in the corridor (by clock x rate, as clock.py), times it starts getting out of the water, and the two rules' lines."""
import re,sys,itertools
def read(a):
    d=f'tw/out/{a}-stage/707-r1/console.txt'; sec=None;day=0;R=[];T=[];low=brth=0;died=[]
    for l in open(d,errors='replace'):
        m=re.match(r'\[(\d+):(\d+):(\d+)\]',l)
        if m:
            s=int(m[1])*3600+int(m[2])*60+int(m[3])
            if sec is not None and s<sec-40000: day+=86400
            sec=s
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: T.append((sec+day,int(k[1])))
        g=re.search(r'INFO\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g: R.append((sec+day,tuple(map(int,g.groups()[:3])),g[4]))
        if re.search(r'\bSol\b',l) and 'keeps to the low way' in l: low+=1
        if re.search(r'\bSol\b',l) and 'no breath for its way under water' in l: brth+=1
        if ' died at ' in l: died.append(l.split('INFO]: ')[1][:110])
    rate=(T[-1][1]-T[0][1])/max(1,T[-1][0]-T[0][0]); c=0;starts=0;run=0;longest=0;b=None
    for x,y in zip(R,R[1:]):
        p=x[1]
        if -14<=p[0]<=-10 and 54<=p[1]<=61 and 54<=p[2]<=66: c+=y[0]-x[0]
    for i,x in enumerate(R):
        w='of the water' in x[2]
        if w and (i==0 or 'of the water' not in R[i-1][2]): starts+=1;b=x[0]
        if not w and b is not None: longest=max(longest,x[0]-b); b=None
    return dict(a=a,ticks=round(c*rate),starts=starts,low=low,breath=brth,rate=round(rate),longest=longest,died=died)
G={'7cf60103':['waterY1','waterY2','waterY3','waterY4','waterY5','waterY6'],'f498a786':['waterX1','waterX2','f498Y3','f498Y4','f498Y5','f498Y6'],'1be3bde4':['f35Y1','f35Y2']}
V={}
for g,names in G.items():
    print('==',g); V[g]=[]
    for n in names:
        try: r=read(n)
        except FileNotFoundError: print('  ',n,'missing'); continue
        V[g].append(r['ticks']); print('  ',r)
    print('   at 5,000 or more:',sum(v>=5000 for v in V[g]),'of',len(V[g]))
a,b=V['7cf60103'],V['f498a786']; al=a+b
U=lambda s,t: sum((x>y)+.5*(x==y) for x in s for y in t)
u=U(a,b); mid=len(a)*len(b)/2; k=n=0
for c in itertools.combinations(range(len(al)),len(a)):
    s=[al[i] for i in c]; t=[al[i] for i in range(len(al)) if i not in c]; n+=1; k+=abs(U(s,t)-mid)>=abs(u-mid)-1e-9
print('rank test two-sided p',round(k/n,3),'U',u,'of',len(a)*len(b))
