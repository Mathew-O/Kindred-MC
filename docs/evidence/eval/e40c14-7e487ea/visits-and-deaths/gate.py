"""F-25c6k7: for each life after a death, from the first End: Prepare step (its gate) to a shield and a chestplate made. gate.py <console>..."""
import sys,bisect
from rod import *
def clock(L):
    t=[]
    for i,l in enumerate(L):
        m=re.search(r'(?:asked again at tick |died at .*\(tick )(\d+)',l)
        if m and (not t or t[-1][1]<=int(m[1])<=t[-1][1]+6000): t.append((i,int(m[1])))
    ks=[k for k,_ in t]
    def tk(i):
        j=bisect.bisect_left(ks,i)
        if j==0: return t[0][1]
        if j==len(ks): return t[-1][1]
        (a,x),(b,y)=t[j-1],t[j]; return int(x+(y-x)*(i-a)/max(1,b-a))
    return tk
if __name__=="__main__":
  for f in sys.argv[1:]:
      L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]
      for w in ('Kindred','Echo','Sol'):
          cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
          for n,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
              g=None; ev=[]; cross=None; iron=0
              for i in range(a,b):
                  l=L[i]
                  if w not in l: continue
                  if g is None and re.search(w+r' goal at .*: End: Prepare',l): g=i
                  m=re.search(w+r' native_craft COMPLETED \[Craft (iron chestplate|shield)',l)
                  if m: ev.append((i,m[1]))
                  m=re.search(w+r': (.*?) \(F-25c6k7\)',l)
                  if m: ev.append((i,'WAIVED chest' if 'stalled' in m[1] else 'WAIVED '+m[1].split('Nether trip: ')[-1]))
                  m=re.search(w+r' picked up (\d+) minecraft:raw_iron\b',l); iron+=int(m[1]) if m else 0
                  if w+' steps through the portal from overworld' in l and cross is None: cross=i
              print(s,w,n,'lasted',tk(b)-tk(a),'gate +%s'%(tk(g)-tk(a) if g else None),'iron',iron,'; '.join('%s %+d'%(e,tk(i)-tk(g if g else a)) for i,e in ev) or '-','crossed %+d after gate'%(tk(cross)-tk(g if g else a)) if cross else '')
