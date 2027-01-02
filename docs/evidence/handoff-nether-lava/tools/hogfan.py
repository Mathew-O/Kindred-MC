import re,math
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
P=re.compile(r'TRACE t(\d+) at (\S+) (\S+) (\S+) v (\S+) (\S+) (\S+) ground (\w+) fall (\S+) health (\S+) hurt (\d+) hoglin (\S+) (\S+) (\S+) lava')
need=[];wait=[];firstfree={6.3:[],8.2:[]}
def reach(px,pz,hx,hz):
    a=math.atan2(pz-hz,px-hx); best=99
    for t in(0,45,-45,90,-90):
        c=math.cos(a+math.radians(t))
        if c<-1e-6: best=min(best,px/-c)
    return best
for n in range(1,41):
    T=[]
    for l in open(f'{S}hog40x{n}.log',errors='replace'):
        m=P.search(l)
        if m: T.append((float(m[2]),float(m[4]),m[8]=='true',int(m[11]),float(m[12]),float(m[14]),float(m[3])))
    for i in range(1,len(T)):
        a,b=T[i-1],T[i]
        if a[2] and not b[2] and b[6]-a[6]>.3 and b[3]==0: need.append((reach(a[0],a[1],a[4],a[5]),n,round(a[0],2)))
        if b[3]==9 and a[3]!=9 and T[i-1][3]!=10: pass
        if b[3]>a[3]:
            j=i
            while j<len(T)-1 and not(T[j][2] and j>i+1): j+=1
            aw=math.degrees(math.atan2(a[1]-a[5],a[0]-a[4])); th=math.degrees(math.atan2(T[j][1]-a[1],T[j][0]-a[0])); d=(th-aw+180)%360-180
            print('blow run',n,'air' if not a[2] else 'ground','carried %.2f'%math.hypot(T[j][0]-a[0],T[j][1]-a[1]),'turned %.0f from straight back'%d,'ends %.2f from lava'%T[j][0])
print('jumps',len(need)); 
for L in(3.6,4.4,5,6.3,8.2): print('a fan of',L,'would rule out',sum(r[0]<=L for r in need),'of',len(need))
print(sorted(round(r[0],1) for r in need)[:40])
