import re,sys,collections
cur=None;P={}
for l in open(sys.argv[1],errors='replace'):
    m=re.search(r'REP (\w+?)(\d\d)\b',l)
    if m: cur=(m[1],m[2]); P[cur]=dict(k=None,sb=0,hc=0,cl=0,t=None,t0=None,ate=None,res='',beef='',back=0,wall=0,n=0); continue
    if not cur: continue
    p=P[cur]
    m=re.search(r'asked again at tick (\d+)',l)
    if m: p['t']=int(m[1]); p['t0']=p['t0'] or p['t']
    m=re.search(r'Supper goal at \S+ \S+ \S+: (.*)',l)
    if m:
        g=m[1].split(' - ')[-1]
        k='back' if 'back the way it came' in g else 'climb' if 'Climb' in g else 'hunt' if re.match('Hunt|Approach|Pick up food',g) else 'look' if g.startswith('Explore') else None
        p['n']+=1
        if k:
            a=p['k']
            if a and a!=k:
                s={a,k}; p['sb']+= s=={'back','climb'}; p['hc']+= 'hunt' in s and bool(s&{'back','climb'}); p['cl']+='look' in s and bool(s&{'back','climb'})
            p['k']=k; p['back']+=k=='back'
    m=re.search(r'picked up (\d) minecraft:beef',l)
    if m: p['beef']+=m[1]; p['at']=p['at'] if p.get('at') else (p['t'] or 0)-(p['t0'] or 0)
    m=re.search(r'Rods home \(EATS\): (.*?)(\d+) ticks in, ([\d.]+) health, food (\d+): (.{0,90})',l)
    if m and not p['res']: p['res']=m[1][:34]+m[2]+' h'+m[3]+' '+m[5][-60:]
for k in sorted(P):
    p=P[k]; print(*k,'stair/back',p['sb'],'hunt/climb',p['hc'],'look/climb',p['cl'],'beef',p['beef'],'at',p.get('at'),'|',p['res'])
for t in sorted({k[0] for k in P}):
    X=[P[k] for k in P if k[0]==t]; print(t,len(X),'red',sum(not x['res'].startswith('as wanted') for x in X),{c:(sum(x[c] for x in X),sum(x[c]>=6 for x in X)) for c in('sb','hc','cl')},'(sum, plays with 6+)')
