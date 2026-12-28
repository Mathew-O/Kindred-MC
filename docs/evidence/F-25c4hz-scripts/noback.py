"""Every frame given up by "no way back up to it": the steps of its dig back, how high they got, the time in which none was asked, and what the player did in it."""
from slow2 import *
import collections
OWN=re.compile(r'Cast: dig back up to the frame')
rows=[]
for b in('c18','c19'):
  for d in sorted(Path('../a/'+b).iterdir()):
    try: L,r=lines(b,d.name)
    except Exception: continue
    for p in('Echo','Sol','Kindred'):
      own=[(t,x[len(p)+1:]) for t,x in L if x.startswith(p+' ')]
      G=[(t,int(m[2]),m[4]) for t,x in own for m in [re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)] if m]
      for t,x in own:
        m=re.match(r'gives up the frame site at (-?\d+), (-?\d+), (-?\d+): no way back up to it from (-?\d+), (-?\d+), (-?\d+)',x)
        if not m: continue
        o=tuple(map(int,m.group(1,2,3))); me=int(m[5])
        prev=max((u for u,y in own if u<t and ('gives up the frame site' in y or 'built and lit' in y)),default=0)
        casts=[u for u,y in own if prev<u<=t and re.match(r'native_cast COMPLETED \[Cast obsidian',y)]
        n=len(casts); back=[(u,y,g) for u,y,g in G if t-20000<u<=t and OWN.search(g)]
        # spans of what was given in the 1,800 ticks before
        W=[(u,y,g) for u,y,g in G if t-2400<=u<=t]; sp=collections.OrderedDict()
        last=[]; 
        for (u,y,g),(v,_,_) in zip(W,W[1:]+[(t,0,'')]):
          k=re.sub(r'\(tried.*?\)','',re.sub(r'-?\d+','#',g)); k=re.sub(r'^\w+: |Cast the portal frame from lava and water - ','',k)[:60]
          if last and last[-1][0]==k: last[-1][2]+=v-u; last[-1][3]=y
          else: last.append([k,round(u-t),v-u,y])
        nx=[u for u,y in own if u>t and re.match(r'native_cast COMPLETED \[Cast obsidian',y)]; lit=next((u for u,y in own if u>t and 'built and lit' in y),None)
        again=nx[n-1] if len(nx)>=n and n else None
        ev=[(round(u-t),y[:110]) for u,y in own if t-2400<=u<=t and ('gained nothing' in y or 'dig back up' in y and 'BLOCKED' in y)]
        rows.append((b,d.name,p,round(t),n)); print(f"\n## {b} {d.name} {p} {round(t)} cast {n}, {o[1]-me} under; as many again after {again and round((again-t)/1200,1)} min, lit {lit and round((lit-t)/1200,1)}; dig-back steps before {len(back)}, last {back and round(back[-1][0]-t)}")
        for q in last[-16:]: print('   ',q[1],round(q[2]),q[3],q[0])
        for e in ev[-4:]: print('    !',e)
