"""What a player does tick by tick, from the throwaway log of ticklog.patch: ticks.py LOG"""
import sys,re,collections,statistics as S
A=collections.defaultdict(list)
for l in open(sys.argv[1],errors='replace'):
  m=re.search(r'V3\|(.*)$',l)
  if m:
    f=m[1].rstrip().split('|'); A[f[0]].append((int(f[1]),int(f[2]),f[3],float(f[4]),float(f[5]),float(f[6]),f[8]))
tot=collections.Counter(); runs=collections.defaultdict(list); ms=[]; 
for w,v in A.items():
  prev=None; c=collections.Counter(); 
  for a,b in zip(v,v[1:]):
    if b[0]-a[0]!=1: continue
    ms.append((b[1]-a[1])/1000); mv=((b[3]-a[3])**2+(b[5]-a[5])**2)**.5>.02 or abs(b[4]-a[4])>.02
    k=(re.sub(r' (north|east|south|west)\b.*| for a .*','',a[6]), a[2], 'moves' if mv else 'still'); c[k]+=1; tot[k]+=1
  n=sum(c.values()); print(w,n)
n=sum(tot.values()); print('ticks',n,'ms a tick med',round(S.median(ms),2),'mean',round(S.mean(ms),2))
for k,x in tot.most_common(26): print('  ',k,x,round(x/n,3))
d=collections.Counter()
for (kind,act,mv),x in tot.items():
  if kind in('Cut through','Make a way'): d['mining' if act=='BREAK_MINING' else 'walking' if mv=='moves' else act+' still']+=x
s=sum(d.values()); print('digging ticks',s,[(k,x,round(x/s,3)) for k,x in d.most_common()])
# phases per break
for w,v in A.items():
  cur=None
  for t in v:
    p=t[2]
    if cur and cur[0]==p: cur[1]+=1
    else:
      if cur: runs[cur[0]].append(cur[1])
      cur=[p,1]
for p,x in runs.items(): print(p,len(x),'mean',round(S.mean(x),2),'med',S.median(x))
