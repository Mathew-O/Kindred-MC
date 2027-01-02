import re,glob,collections,statistics as st
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
C=collections.defaultdict(list); L=collections.Counter(); runs=0; who=[]
for ab in 'ab':
  for i in range(1,21):
    try: t=open(S+f'c5{ab}{i}.log',errors='replace').read()
    except FileNotFoundError: continue
    runs+=1
    for m in re.finditer(r'Blaze-heal fixture: (\w+), (-?\d+) ticks in: died (\w+); health ([\d.]+), least ([\d.]+); first on the blaze at tick (-?\d+) with (-?[\d.]+); fights (\d+); bread (\d+); the blaze (\w+); hidden (\w+), walks stopped (\d+); idle in its sight (\d+) at most; first hidden at (-?\d+), first bite after at (-?\d+)',t):
        C[m[1]].append((int(m[2]),m[3],float(m[4]),float(m[5]),int(m[6]),float(m[7]),int(m[8]),m[10],int(m[13]),int(m[14]),int(m[15])))
    for k in ('nothing to get behind, a block in hand','breaks off its meal','caught eating twice','back-off from the blaze goes on',"walk out of the blaze's sight goes on",'no gain in',' ends "'):
        n=sum(1 for l in t.split('\n') if 'F-25c4fh' in l and k in l)
        if n: L[k]+=1; 
        if n and k in ('nothing to get behind, a block in hand','breaks off its meal','caught eating twice','back-off from the blaze goes on'): who.append((ab+str(i),k,n))
print('runs',runs,dict(L)); print(who)
for k,v in C.items():
    q=lambda n:(min(x[n] for x in v),round(st.median(x[n] for x in v),1),max(x[n] for x in v))
    print(k,len(v),'died',sum(x[1]=='true' for x in v),'blaze dead',sum(x[7]=='dead' for x in v),'end tick',q(0),'end health',q(2),'mean',round(st.mean(x[2] for x in v),2),'least',q(3),'begun',q(4),'with',q(5),'fights',q(6),'idle',q(8),'hidden',q(9),'bite',q(10))
