import re,glob,sys,bisect
from ep import load
P=re.compile(r'^(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
out=[]
for a in ('a16','b16','c17'):
  for f in sorted(glob.glob(f'z{a}/*/*/console.txt')):
    s=f.split('/')[1]; L,tick=load(f)
    pos={p:[] for p in('Kindred','Sol','Echo')}; ends=[]; ev={p:[] for p in pos}
    for i,l in enumerate(L):
      m=P.match(l)
      if m: pos[m[1]].append((tick(i),int(m[2]),int(m[3]),int(m[4]),m[5]));continue
      m=re.match(r'(\w+) (-?\d+) below the fortress\'s deck at (-?\d+), (-?\d+), (-?\d+): up on it, (\d+) ticks on',l)
      if m: ends.append((tick(i),m[1],'n10',tuple(map(int,m.group(3,4,5))),int(m[2])))
      m=re.match(r'(\w+) is up on the fortress at (-?\d+), (-?\d+), (-?\d+), ',l)
      if m: ends.append((tick(i),m[1],'n8',tuple(map(int,m.group(2,3,4))),None))
      m=re.match(r'(Kindred|Sol|Echo) (came along the fortress|died at|.*below the fortress.s deck.*(goes back|climbs)|leaves the Nether|.*blaze rod)',l)
      if m: ev[m[1]].append((tick(i),l[:110]))
    for t,p,k,c,u in ends:
      q=[x for x in pos[p] if t<=x[0]<=t+12000]
      far=lambda n: next((x[0]-t for x in q if ((x[1]-c[0])**2+(x[3]-c[2])**2)**.5>n),None)
      near=sum(1 for x in q if ((x[1]-c[0])**2+(x[2]-c[1])**2+(x[3]-c[2])**2)**.5<=12)
      e=next((x for x in ev[p] if x[0]>t),None)
      came=next((x[0]-t for x in ev[p] if x[0]>=t and 'came along' in x[1]),None)
      died=next((x[0]-t for x in ev[p] if x[0]>=t and 'died' in x[1]),None)
      print(a,s,p,t,k,c,'u',u,'>8:',far(8),'>24:',far(24),'near',near,'of',len(q),'came',came,'died',died)
