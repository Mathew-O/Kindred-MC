import sys,os,re,glob
S='/tmp/claude-0/s/972100221791/scratchpad'
src=open(S+'/leaves.py').read().split("T=collections.defaultdict")[0]
for nm,fs in [('e40c13',glob.glob(S+'/c13/*console.txt')),('e40c14',glob.glob(S+'/c14/con/x-*.txt')),('fortress-3',glob.glob(S+'/fb3/*'))]:
    sys.argv=['x']+sorted(fs); g={}; exec(src,g); rows=g['rows']
    R=[r for r in rows if r[2] in('skeleton','stray')]
    lf=[r for r in R if r[4] is not None]; kp=[r for r in R if r[4] is None]
    dead=lambda rr:{(r[0],r[1],re.search(r'tick (\d+)',h[2])[1]):h[2] for r in rr for h in r[6] if h[0]=='died'}
    a,b=dead(lf),dead(kp)
    eps=0;last={}
    for r in sorted(lf,key=lambda r:(r[0],r[1],r[3])):
        k=r[:2]
        if k not in last or r[3]-last[k]>200: eps+=1
        last[k]=r[3]
    allshot=sum(1 for f in fs for l in open(f,errors='replace') if re.search(r' died at .*was shot by (Skeleton|Stray)',l))
    q=sorted(r[4] for r in lf)
    wide=sum(1 for r in lf if r[5]>40)
    print(nm,'covers',len(R),'left<=40',len(lf),'median',q[len(q)//2],'episodes',eps,'anchor gap>40:',wide,'| distinct deaths <=100 after leaving',len(a),'; kept',len(kp),'deaths',len(b),'(also in left:',len(set(a)&set(b)),') | all shot deaths',allshot)
    for k,v in a.items(): print('   L',k,re.sub(r'\(tick.*?doing',' doing',v)[:140])
    for k,v in b.items(): print('   K',k,re.sub(r'\(tick.*?doing',' doing',v)[:140])
