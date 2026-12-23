import sys,glob
from rod import *
from dth import deaths
A={'bare':Counter(),'first':Counter()}
for c in sys.argv[1:]:
  A={'bare':Counter(),'first':Counter(),'armoured after':Counter(),'all':Counter()}; det=[]
  for f in sorted(glob.glob(c+'/con/*')):
    L,vs,D=deaths(f)
    for d in D:
        if d['neth'] or (d['seed'],d['w'],d['t'])==('20261030','Sol',162701): continue
        a=int(re.search(r'armour (\d+)',d['rest'])[1])
        grp='bare' if d['gap'] and a==0 else 'first' if d['gap'] is None else 'armoured after'
        if not grp: continue
        g=None; w=d['w']; n=0; hp=None
        for j in range(d['i'],max(0,d['i']-60000),-1):
            m=re.search(w+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',L[j])
            if m and not re.search(r'fight back|outmatched|heal before|waiting for a feas|Interrupted|light the way|Pick up|inventory full|stuck in a wall',m[4]): g=m[4]; break
            if j<d['i'] and w+' died at' in L[j]: break
        k=re.sub(r'\(tried.*','',g or 'nothing else'); k=re.sub(r'-?\d+','#',k)
        q=('looking for food' if re.search('food|animals|[Hh]unt|Approach',k) else 'night: shelter or wait' if re.search('night|daylight|bed',k) else 'logs' if 'log' in k else 'iron' if 'iron' in k.lower() else 'to the portal' if 'ortal' in k else 'stuck, trying elsewhere' if re.search('no way on|no progress|elsewhere',k) else 'its dropped kit' if 'drop' in k.lower() else k[:60])
        A[grp][q]+=1; A['all'][q]+=1; det.append((grp,d['seed'],d['w'],d['t'],d['msg'][:34],q,'Y%d'%d['at'][1],d['fs'][:2] if d['fs'] else None,k[:90]))
  print('##',c); [print(g,sum(A[g].values()),A[g].most_common()) for g in A]
  if 0: [print(*x) for x in det]
