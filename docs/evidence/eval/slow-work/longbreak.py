from slow2 import *
import math
P=('Echo','Sol','Kindred')
if __name__=='__main__':
  tot=collections.Counter();games=collections.defaultdict(set);ex=[]
  for b in('c16a','c16b','c17','c18'):
    for d in sorted(Path(f'../a/{b}').iterdir()):
      s=d.name
      if not s.isdigit(): continue
      L,r=lines(b,s)
      for p in P:
        cur=None
        for t,x in L:
          m=M.GOAL.match(x)
          if m and m[1]==p: cur=(t,norm(m[5]),m[5],(int(m[2]),int(m[3]),int(m[4]))); continue
          m=re.match(p+r' native_break (\w+)(.*)',x)
          if m and cur and t-cur[0]>300 and re.search(r'clear|open|Mine|mine',cur[2].split(' - ')[-1]):
            k=re.sub(r'(clear|mine|Mine).*',r'\1',cur[1].split(' - ')[-1])[:60]; tot[k,m[1]]+=t-cur[0]; games[k,m[1]].add((b,s)); ex.append((round(t-cur[0]),b,s,p,round(cur[0]),m[1],m[2][:60],cur[2][-80:])); cur=None
          elif m: cur=None
  for k,v in tot.most_common(22): print(round(v),'ticks',round(v/1200,1),'min games',len(games[k]),k)
  print()
  for e in sorted(ex,reverse=True)[:26]: print(*e)
