import re,glob
from ep import load
P=re.compile(r'^(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
seen={}
for a in ('a16','b16','c17'):
  for f in sorted(glob.glob(f'z{a}/*/*/console.txt')):
    s=f.split('/')[1]; L,tick=load(f); cut={}; pos={}; E=[]
    for i,l in enumerate(L):
      m=P.match(l)
      if m: pos.setdefault(m[1],[]).append((tick(i),tuple(map(int,m.group(2,3,4))),m[5]))
      m=re.match(r'(\w+) memory forgotten: NETHER_BRICK at (-?\d+), (-?\d+), (-?\d+), its own',l)
      if m: cut.setdefault(m[1],{})[tuple(map(int,m.group(2,3,4)))]=tick(i)
      m=re.match(r"(\w+) (-?\d+) below the fortress's deck at (-?\d+), (-?\d+), (-?\d+): up on it",l) or re.match(r'(\w+) ()is up on the fortress at (-?\d+), (-?\d+), (-?\d+),',l)
      if m:
        c=tuple(map(int,m.group(3,4,5))); k=(a,s,m[1],c); t=tick(i)
        if k in seen and t-seen[k]<6000: seen[k]=t; continue
        seen[k]=t; C=cut.get(m[1],{})
        own=[x for x in (c,(c[0],c[1]+1,c[2])) if x in C and t-C[x]<6000]
        E.append((t,m[1],c,m[2],own))
    for t,p,c,u,own in E:
      z=t
      for x in pos.get(p,[]):
        if x[0]>=t:
          if x[0]>t+60000: break
          if sum((x[1][j]-c[j])**2 for j in (0,2))**.5<=10: z=x[0]
          elif x[0]-z>1200: break
      print(a,s,p,t,c,'under',u,'CUT' if own else '-', 'stays within 10 for',z-t)
