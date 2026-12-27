import sys,re; sys.path.insert(0,sys.argv[2])  # where tl.py is (../overworld-deaths/scripts)
from tl import load
SEEDS="101 202 303 404 505 606 707 8675309 20261030 31102026".split()
tot={}
for b in('c72','c73','c74','c76'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      last=None;stay=None
      pat=re.compile(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
      ev=[]
      for i,l in enumerate(L):
        m=pat.match(l)
        if m: ev.append((i,tuple(map(int,m.groups()[:3])),m[4]))
        elif l.startswith(p+' died at'): ev.append((i,None,'DIED'))
      ev.append((len(L)-1,None,'END'))
      n=0
      hand=False
      for k,(i,at,g) in enumerate(ev):
        if at is None: hand=False; continue
        u='out from under the water' in g
        if u and 'by hand' in g: hand=True; hi=i
        nx=ev[k+1][2]
        if u and hand and 'out from under the water' not in nx and tick(i)-tick(hi)<1200:
          # stay: how long it then stays within 8 blocks with no dig or climb step of its own
          t0=tick(i);dig=None;j=k+1;why='END'
          while j<len(ev):
            q,a2,g2=ev[j]
            if a2 is None: why=g2;break
            if max(abs(a2[c]-ev[k+1][1][c]) if ev[k+1][1] else 0 for c in(0,2))>8 or (ev[k+1][1] and abs(a2[1]-ev[k+1][1][1])>8): why='left';break
            if re.search(r'clear |dig |step up|step aside|pillar|Pillar|Tunnel|Cut ',g2) and 'shelter' not in g2: why='digs on: '+g2[-60:];break
            j+=1
          t1=tick(ev[min(j,len(ev)-1)][0])
          if t1-t0>=600: tot.setdefault(b,[]).append((s,p,t0,t1-t0,why,ev[k+1][1],nx[:70]))
          hand=False
for b in tot:
    for x in tot[b]: print(b,*x)
    print(b,len(tot[b]),'stays',round(sum(x[3] for x in tot[b])/1200,1),'player min')
