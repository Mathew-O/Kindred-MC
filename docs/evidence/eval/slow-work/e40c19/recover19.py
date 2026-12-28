"""Every 'Hole up: recover behind the wall' of fifty games: how long, and the health and hunger last said before it and first said after."""
from slow2 import *
from collections import defaultdict
H=re.compile(r'health (-?[\d.]+), food (\d+)')
tot=defaultdict(lambda:defaultdict(float)); N=defaultdict(int); G=defaultdict(set); rows=[]
for b in('c16a','c16b','c17','c18','c19'):
  for d in sorted(Path('../a/'+b).iterdir()):
    if not (d/d.name/'eval-result.json').exists() and d.name=='enc': continue
    L,r=lines(b,d.name)
    for p in('Echo','Sol','Kindred'):
      st=[];g=[]
      for t,x in L:
        if not x.startswith(p+' '): continue
        m=H.search(x)
        if m: st.append((t,float(m[1]),int(m[2])))
        m=re.match(p+r' goal at \S+ \S+ \S+ (.*)',x)
        if m: g.append((t,m[1]))
      i=0
      while i<len(g):
        if 'recover behind the wall' in g[i][1]:
          t0=g[i][0]; s=0; j=i
          while j<len(g) and re.search('Hole up',g[j][1]) and j+1<len(g):
            if 'recover behind the wall' in g[j][1]: s+=g[j+1][0]-g[j][0]
            j+=1
          e=g[j][0]
          a=[q for q in st if q[0]<=t0]; z=[q for q in st if q[0]>=e]
          A=a[-1] if a else None; Z=z[0] if z else None
          rows.append((b,d.name,p,round(t0),round(s),A and (A[1],A[2],round(t0-A[0])),Z and (Z[1],Z[2],round(Z[0]-e)))); i=max(j,i+1)
        else: i+=1
def cls(r): return 'not said' if not r[5] or r[5][2]>1200 else 'hunger 18+' if r[5][1]>=18 else 'hunger 17-'
for r in rows: c=cls(r); tot[c][r[0]]+=r[4]/1200; N[c]+=1; G[c].add(r[:2])
for c in tot: print(c,'spells',N[c],'games',len(G[c]),{b:round(v,1) for b,v in tot[c].items()},'all',round(sum(tot[c].values()),1))
for c in tot:
  z=[r for r in rows if cls(r)==c]; print(c,'over 1,200 ticks:',sum(1 for r in z if r[4]>1200),'min in them',round(sum(r[4] for r in z if r[4]>1200)/1200,1))
print('longest'); [print(' ',r) for r in sorted(rows,key=lambda r:-r[4])[:40]]
