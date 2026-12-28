import sys,math,collections,statistics,io,contextlib
with contextlib.redirect_stdout(io.StringIO()):
    sys.argv=['x','kcw']; exec(open('cubread.py').read())
T=[];stand=off=0;wb=wbhit=0;sh=collections.Counter();n=0;byend=collections.Counter()
for r in R:
    if not r['spells']: continue
    n+=1; A={a[0]:a for a in r['at']}
    for a,e in r['spells']:
        T.append(e-a+20); ks=[k for k in r['keep'] if a<=k[0]<=e]; stand+=sum(k[1]=='stands' for k in ks); off+=sum(k[1]=='off' for k in ks)
        h=[x for x in r['hits'] if a<x[0]<=e+20]
        for x in h:
            g=[q[1] for q in r['goals'] if q[0]<=x[0]][-1:]; sh[(g or ['?'])[0].split(' - ')[-1].split(' (tried')[0][:45]]+=1
        far=max((A[t][3] or 0 for t in A if a<=t<=e+60),default=0)
        nxt=[t for t in A if e+20<t<=e+620 and (r['dead'] is None or t<=r['dead'][0])]
        goal=[q for q in r['goals'] if e<q[0]<=e+300 and not any(w in q[1] for w in('fight back','Fight','Back off','Keep away'))]
        close=next((t for t in sorted(nxt) if A[t][3] is not None and A[t][3]<=3.5),None)
        if far>=8 and goal and close:
            p=A.get(goal[0][0]) or A[min(A,key=lambda t:abs(t-goal[0][0]))]; mv=math.dist(p[6],A[close][6])
            if mv>=3: wb+=1; hit=any(close-20<=x[0]<=close+100 for x in r['hits']); wbhit+=hit; print('walk back',r['case'],r['n'],'spell',a,e,'far',far,goal[0][1].split(' - ')[-1][:40],'close at',close,'moved',round(mv,1),'hit' if hit else '','dead' if r['dead'] and r['dead'][0]-close<300 else '')
        elif far>=8 and close: byend['cube came, no walk']+=1
        else: byend['no closing' if not close else 'never 8 off']+=1
print('plays acted',n,'of 24; spells',len(T),'median',statistics.median(T),'max',max(T),'| lines off/stands',off,stand,'| walk backs',wb,'hit after',wbhit,byend,'\nhits in a spell by the task then',sh.most_common())
for r in R:
    if r['dead'] or any(k[0]>=3400 for k in r['keep']):
        print('\n',r['case'],r['n'],r['dead'],r['spells']); 
        print('  goals',[(t,g.split(' - ')[-1][:38]) for t,g in r['goals']][-14:])
        print('  at',[(a[0],a[1],a[2],a[3],a[4],a[5]) for a in r['at'][-90 if not r['dead'] else -45::9 if not r['dead'] else 5]])
