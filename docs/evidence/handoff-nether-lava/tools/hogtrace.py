import re,glob
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
P=re.compile(r'TRACE t(\d+) at (\S+) (\S+) (\S+) v (\S+) (\S+) (\S+) ground (\w+) fall (\S+) health (\S+) hurt (\d+) hoglin (\S+) (\S+) (\S+) lava (\w+) task (.*)')
rows=[];hits=[]
for n in range(1,41):
    T=[]
    for l in open(f'{S}hog40x{n}.log',errors='replace'):
        m=P.search(l)
        if m: T.append((int(m[1]),*map(float,m.group(2,3,4,5,6,7)),m[8]=='true',float(m[9]),float(m[10]),int(m[11]),*map(float,m.group(12,13,14)),m[15]=='true',m[16]))
    lava=any(t[14] for t in T); jumps=0
    for i in range(1,len(T)):
        a,b=T[i-1],T[i]
        if b[10]==9 and a[10]!=9:
            x0,z0=a[1],a[3]; j=i
            while j<len(T)-1 and not (T[j][7] and j>i+1): j+=1
            hits.append((n,i,a[7],round(a[1],2),round(T[j][1]-a[1],2),round(((T[j][1]-a[1])**2+(T[j][3]-a[3])**2)**.5,2),max(t[2] for t in T[i:j+1])-a[2],T[j][14], round(min(t[1] for t in T[i:j+1]),2)))
        if a[7] and not b[7] and b[5]>0.3 and b[10]==0: jumps+=1
    rows.append((n,len(T),lava,sum(h[0]==n for h in hits),jumps,min((t[1] for t in T),default=None)))
print('runs',len(rows),'lava',[r[0] for r in rows if r[2]]); print('ticks',sorted(r[1] for r in rows)); print('min x per run',sorted(r[5] for r in rows))
print('blows',len(hits),'grounded before',sum(h[2] for h in hits)); print('in lava after',[h for h in hits if h[7]])
g=[h for h in hits]; print('throw length',sorted(h[5] for h in g)); print('toward lava (dx<0)',sorted(h[4] for h in g if h[4]<0)[:20]); print('blows taken with x<2',[h for h in g if h[3]<2][:40])
print('--- each blow: run, tick in fight, player rel x (lava edge at 0), z, y; hoglin rel; landing dx dz; flight peak; min x')
fj=[]
for n in range(1,41):
    T=[]
    for l in open(f'{S}hog40x{n}.log',errors='replace'):
        m=P.search(l)
        if m: T.append((int(m[1]),*map(float,m.group(2,3,4,5,6,7)),m[8]=='true',float(m[9]),float(m[10]),int(m[11]),*map(float,m.group(12,13,14))))
    first=next((i for i in range(1,len(T)) if T[i-1][7] and not T[i][7]),None)
    fj.append((round(T[first-1][1],1),round(T[first-1][3],1),first))
    for i in range(1,len(T)):
        a,b=T[i-1],T[i]
        if b[10]==9 and a[10]!=9:
            k=i
            while k>0 and not T[k-1][7]: k-=1
            j=i
            while j<len(T)-1 and not (T[j][7] and j>i+1): j+=1
            print(n,i,'x%.2f z%.2f y%.2f'%a[1:4:2]+'' if 0 else (n,i,'at x %.2f z %.2f y %.2f'%(a[1],a[3],a[2]),'air ticks before',i-k,'hoglin x %.2f z %.2f'%(a[11],a[13]),'landed dx %.2f dz %.2f'%(T[j][1]-a[1],T[j][3]-a[3]),'v %.2f %.2f %.2f'%b[4:7],'min x %.2f'%min(t[1] for t in T[i:j+1])))
print('first leaves ground at (x,z,tick):',sorted(fj))
