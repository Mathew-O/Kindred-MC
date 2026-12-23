import sys,glob
from gate import clock
from rod import *
def kind(k):
    return None if re.search(r'fight back|outmatched|heal before|waiting for a feas|Interrupted|light the way|Pick up|inventory full|stuck in a wall',k) else 'food' if re.search('food|animals|[Hh]unt|Approach',k) else 'night' if re.search('night|daylight|bed',k) else 'logs' if 'log' in k else 'iron' if 'iron' in k.lower() else 'other'
for c in ('c13','c14'):
    T=Counter(); H=Counter(); perseed=Counter()
    for f in sorted(glob.glob(c+'/con/*')):
        L=load(f); tk=clock(L); vs=visits(f); inv={}
        for w in('Kindred','Echo','Sol'):
            spans=[(v['line'],v['endline']) for v in vs if v['who']==w]; prev=None; last='other'
            for i,l in enumerate(L):
                if w not in l: continue
                m=re.search(w+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
                if m or f'{w} respawned at' in l or f'{w} died at' in l:
                    if prev is not None: 
                        d=tk(i)-tk(prev[0]); T[prev[1]]+=d
                        if 'hurt and out' in prev[2]: H['hurt and out of food']+=d
                    if not m: prev=(i,'other','') if 'respawned' in l else None; continue
                    if any(a<=i<=b for a,b in spans): prev=None; continue
                    q=kind(m[4]); last=q or last; prev=(i,last,m[4])
    tot=sum(T.values()); print(c,'Overworld player-hours %.1f'%(tot/72000),{k:round(v/72000,1) for k,v in T.most_common()},{k:round(v/72000,1) for k,v in H.items()})
