import re,sys,collections
from cr import read,SEEDS
def lab(t):
    t=re.sub(r'-?\d+, -?\d+, -?\d+','',t); t=re.sub(r'\b(north|south|east|west)\b','DIR',t)
    return re.sub(r'\s+',' ',t).strip()[:48]
if __name__=='__main__':
  a=sys.argv[1]; al=collections.Counter()
  for s in SEEDS:
    L,tick,X,H=read(a,s)
    for h in H:
      if not h['end'].startswith('let through'): continue
      p=h['p'];c=collections.Counter();pos=None;path=[];foods=[]; hurt=0; ends=[]; beds=0; tl=collections.Counter()
      for i in range(h['i0'],h['i1']+1):
        l=L[i]
        if p not in l: continue
        m=re.match(p+r' crossing held: nothing to eat \(food (\d+), saturation [\d.]+\): (.*) \(F-25c6j1\)',l)
        if m: c[lab(m[2])]+=1; foods.append(int(m[1]))
        m=re.match(p+r' goal at (\S+) (\S+) (\S+): (.*)',l)
        if m: path.append((int(m[1]),int(m[2]),int(m[3])))
        if p+' hurt fast' in l: hurt+=1
      h['c']=c
      far=max((abs(x-path[0][0])**2+abs(z-path[0][2])**2)**.5 for x,y,z in path) if path else 0
      print(f"\n{a} {s} {p} {h['t0']}..{h['t1']} {h['end'][20:]} | {h['ticks']}t lit {h['lit']} idle {h['idle']} | food {foods[:1]}->{h['food']} | y {path[0][1] if path else ''}..{max(y for x,y,z in path) if path else ''} far {far:.0f} hurt {hurt} | ate {h['ate'][:90]}")
      print('    ',', '.join(f'{v} {k}' for k,v in c.most_common(7)))
