import re,sys,bisect,math
f,p,a,z,P=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4]),tuple(map(int,sys.argv[5].split(',')))
L=[re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?','',l.rstrip('\n')) for l in open(f,errors='replace')];at=[];tk=[]
for i,l in enumerate(L):
    m=re.search(r'asked again at tick (\d+)',l)
    if m and (not tk or int(m[1])>=tk[-1]): at.append(i);tk.append(int(m[1]))
def tick(i):
    k=bisect.bisect(at,i); return tk[0] if k==0 else tk[-1] if k==len(at) else int(tk[k-1]+(tk[k]-tk[k-1])*(i-at[k-1])/max(1,at[k]-at[k-1]))
T=[]
for i,l in enumerate(L):
    m=re.search(r'\b'+p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
    if m and a<=tick(i)<=z: T.append((tick(i),tuple(map(int,m.groups()[:3])),m[4]))
near=min(T,key=lambda x:math.dist(x[1],P)); last=[x for x in T if math.dist(x[1],P)<12]
print(p,'last within 12 of its portal at',last[-1][:2] if last else None,'nearest',near[:2]); s=(last[-1] if last else near)[0]
R=[x for x in T if x[0]>=s]; big=[]
for u,v in zip(R,R[1:]):
    dy=v[1][1]-u[1][1]; h=math.hypot(v[1][0]-u[1][0],v[1][2]-u[1][2])
    if dy<=-2: big.append((v[0],u[1],v[1],v[2][:60]))
print('steps on the way out',len(R),'falls of two or more between two of its lines',len(big)); [print('   ',*b) for b in big[:14]]
print('bridges, pillars, stairs:',sum(bool(re.search('bridge|pillar|stairs',x[2])) for x in R),'end',R[-1][:2])
for q in R[::max(1,len(R)//14)]: print('  ',q[0],q[1])
