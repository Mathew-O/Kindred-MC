import re,sys,math
from collections import Counter
O=sys.argv[1]
G=re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
V=[('Echo','14:31:26','14:41:08',(112,73,-130)),('Echo','14:53:40','15:01:21',(112,73,-130)),('Echo','15:17:49','15:24:12',(112,73,-130)),('Kindred','15:17:08','15:27:37',(112,69,-97))]
L=[(m[1],m[2],(int(m[3]),int(m[4]),int(m[5])),m[6]) for l in open(O+'/console-snap.txt',errors='replace') if (m:=G.match(l))]
for p,a,b,B in V:
    r=[g for g in L if g[1]==p and a<=g[0]<=b]
    arr=next((i for i,g in enumerate(r) if math.hypot(g[2][0]-B[0],g[2][2]-B[2])<=24),None)
    if arr is None: print(p,a,'never within 24'); continue
    r=r[arr:]; f=[math.hypot(g[2][0]-B[0],g[2][2]-B[2]) for g in r]
    bins=Counter('0-8' if x<=8 else '8-16' if x<=16 else '16-24' if x<=24 else '24-32' if x<=32 else '32+' for x in f)
    back=0; out=False; peaks=[];pk=0
    for g,x in zip(r,f):
        if x>24: out=True; pk=max(pk,x)
        elif out: out=False; back+=1; peaks.append(round(pk)); pk=0
    after=Counter(re.sub(r'-?\d+','N',re.sub(r' \(tried.*','',g[3])) for g,x in zip(r,f) if x>24)
    print('==',p,a,b,'from',r[0][0],'lines',len(r),'flat dist max %.0f'%max(f),dict(bins),'| went past 24 and came back',back,'times, peaks',peaks[:12],'| still out at end',out)
    print('   steps while past 24:',after.most_common(5))
    print('   box x %d..%d z %d..%d y %d..%d'%(min(g[2][0] for g in r),max(g[2][0] for g in r),min(g[2][2] for g in r),max(g[2][2] for g in r),min(g[2][1] for g in r),max(g[2][1] for g in r)))
