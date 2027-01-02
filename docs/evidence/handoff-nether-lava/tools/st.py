import re,sys,glob
for f in sorted(glob.glob(sys.argv[1]+'/runs/stmt[0-9].log')+glob.glob(sys.argv[1]+'/runs/stct[0-9].log')):
    T=[];held=[]
    for l in open(f,errors='replace'):
        m=re.search(r'STAIRTRACE (\S+) t(\d+) ms(\d+) step (\d+) ground (\S+) y (\S+) old (\S+) new (\S+) vh2 (\S+) records (.*)',l)
        if m: T.append(m.groups())
        m=re.search(r'climb took (\d+) .* (\d+) ticks held',l)
        if m and (not held or held[-1]!=m.groups()): held.append(m.groups())
    n=len(T); dis=[t for t in T if t[6]!=t[7]]
    print(f.split('/')[-1],'ground ticks',n,'old!=new',len(dis),'climbs (ticks, held)',held)
    for t in dis[:4]: print('   differ',t)
    # last climb = slow records; split by gap in time between climbs
    S=[[T[0]]] if T else []
    for a,b in zip(T,T[1:]):
        if int(b[1])-int(a[1])>200 or (int(b[3])<int(a[3])): S.append([])
        S[-1].append(b)
    for c in S:
        d=[(int(b[2])-int(a[2]))/max(1,int(b[1])-int(a[1])) for a,b in zip(c,c[1:])]
        dt=int(c[-1][1])-int(c[0][1]); ms=int(c[-1][2])-int(c[0][2])
        w=[sum(1 for t in c if t[3]==str(s) and 'READY' in t[9] and 'PREPARING' in t[9] or t[3]==str(s) and re.search('PREPARING|PENDING|NEW',t[9])) for s in range(7)]
        print('   climb: %d ticks in %d ms = %.1f ms/tick; ground ticks a step %s'%(dt,ms,ms/max(1,dt),[sum(1 for t in c if t[3]==str(s)) for s in range(7)]))
