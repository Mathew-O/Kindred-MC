exec(open('turning.py').read().split("import glob\ndef tot")[0])
H={(x['b'],x['s'],x['p'],x['t0']):x for x in S if x['turn']>=6}
A=collections.Counter();T=collections.Counter();Tk=collections.Counter();lv=collections.Counter()
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      sp=sorted((x for x in H.values() if (x['b'],x['s'],x['p'])==(b,s,p)),key=lambda x:x['t0']); src=None;prev=None
      for i,l in enumerate(L):
        m=re.match(p+r' way up: depth (\d+) from (.*?) at (-?\d+), (-?\d+), (-?\d+); (.*?) first',l)
        if m: src=(m[2],m[6],tick(i),(int(m[3]),int(m[4]),int(m[5])))
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if not m: continue
        t=tick(i);y=int(m[2])
        if prev:
            X=next((x for x in sp if x['t0']<=prev[0]<=x['t1']),None)
            if X:
                rise=y-prev[1]; k='higher' if rise>0 else 'level' if rise==0 else 'lower'
                q=prev[2] if prev[2] and prev[0]-prev[2][2]<=40 else None
                key=('some by hand' if X['hand'] else 'pickaxe', (q[0].split(',')[0] if q else 'not said')+' / '+(q[1] if q else ''))
                T[key]+=1;A[key,k]+=1;Tk[key]+=min(600,t-prev[0])
        prev=(t,y,src) if ': back the way it came' in m[4] else None
for k,n in T.most_common(): print(n,k,{x:A[k,x] for x in('higher','level','lower')},'ticks',Tk[k])
print('all legs back in turning climbs',sum(T.values()),{x:sum(v for (k,y),v in A.items() if y==x) for x in('higher','level','lower')})
