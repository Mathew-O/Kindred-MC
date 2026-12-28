"""Walks back to iron ore a player saw: how often to the same one, how each ended, and whether that ore was ever mined."""
from slow2 import *
import math
P=('Echo','Sol','Kindred')
if __name__=='__main__':
  allr=[]
  for b in('c16a','c16b','c17','c19'):
    for d in sorted(Path(f'../a/{b}').iterdir()):
      s=d.name
      if not s.isdigit(): continue
      L,r=lines(b,s)
      for p in P:
        V=collections.defaultdict(list); cur=None; mined={}
        for t,x in L:
          m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): .*Back to where it saw iron ore at (-?\d+, -?\d+, -?\d+)',x)
          if m:
            c=m[4]
            if cur and cur[0]==c and cur[3] is None: continue
            cur=[c,t,tuple(map(int,m.group(1,2,3))),None]; V[c].append(cur); continue
          m=re.match(p+r' native_goto (\w+):? ?(.*?)\[Back to where it saw iron ore at (.*?)\]',x)
          if m and cur and cur[0]==m[3] and cur[3] is None: cur[3]=(m[1],round(t-cur[1]),re.sub(r'-?\d+','#',m[2])[:46]); continue
          m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+)',x)
          if m and cur and cur[3] and len(cur)==4: cur.append(tuple(map(int,m.groups())))
          m=re.match(p+r' native_break COMPLETED .*[Mm]ine iron ore at (-?\d+, -?\d+, -?\d+)',x)
          if m: mined[m[1]]=t
        for c,v in V.items():
          if len(v)<3: continue
          e=collections.Counter(a[3][0] if a[3] else '-' for a in v); w=collections.Counter(a[3][2] for a in v if a[3] and a[3][2]); q=tuple(map(int,c.split(', ')))
          near=[round(math.dist(a[4],q)) for a in v if len(a)>4]
          near_m=[1 for k in mined if math.dist(tuple(map(int,k.split(', '))),q)<=3]
          cap=[min(a[3][1],600) if a[3] else 0 for a in v]; allr.append((sum(cap[3:]),sum(cap),b,s,p,c,'times',len(v),dict(e),'over',round(v[-1][1]-v[0][1]),'ended off',sorted(near)[len(near)//2] if near else None,'mined it' if c in mined else 'one within 3 mined' if near_m else 'never',dict(w.most_common(2))))
  allr=[a for a in allr if a[7-0]>=4 or True]
  for b in('c16a','c16b','c17','c19'):
    A=[a for a in allr if a[2]==b]; N=[a for a in A if a[-2]=='never']
    print(b,'ores with 3 walks or more',len(A),'never got',len(N),'| minutes walked back after the third, all',round(sum(a[0] for a in A)/1200,1),'never got',round(sum(a[0] for a in N)/1200,1),'games',len({a[3] for a in N if a[0]>1200}))
  allr.sort(reverse=True)
  for a in allr[:14]: print(a[0],'after the third |',*a[2:14])
