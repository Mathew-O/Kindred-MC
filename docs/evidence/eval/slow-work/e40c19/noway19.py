"""Frames given up, by the obsidian the player itself had cast for them since its last give-up or lit portal, and by what was said. Ticks: from giving up to that player's next lit portal, or none."""
from slow2 import *
from collections import defaultdict
K=lambda x:'no way back up' if 'no way back up' in x else 'no way along' if 'no way along' in x else 'reach' if 'refused: reach' in x else 'sight' if 'refused: sight' in x else 'nothing harvests' if 'harvest' in x else 'else'
T=defaultdict(lambda:defaultdict(int)); G=defaultdict(set); rows=[]
for b in('c16a','c16b','c17','c18','c19'):
  for d in sorted(Path('../a/'+b).iterdir()):
    try: L,r=lines(b,d.name)
    except Exception as e: print(b,d.name,'not read',e); continue
    for p in('Echo','Sol','Kindred'):
      n=0; ev=[]
      for t,x in L:
        if not x.startswith(p+' '): continue
        if x.startswith(p+' native_cast COMPLETED [Cast obsidian'): n+=1
        elif 'gives up the frame site' in x: ev.append((t,'g',K(x),n)); n=0
        elif 'built and lit' in x: ev.append((t,'l','',n)); n=0
      last=None
      for i,(t,k,w,n) in enumerate(ev):
        if k!='g': continue
        q='0' if n==0 else '1-5' if n<6 else '6+'
        T[(w,q)][b]+=1; G[(w,q)].add((b,d.name))
        nx=next((u for u,kk,_,_ in ev[i+1:]),None)
        # time to the next event (give-up or lit)
        rows.append((b,d.name,p,round(t),w,n,round(nx-t) if nx else None))
B=('c16a','c16b','c17','c18','c19')
print('said / cast',*B,'games')
for k in sorted(T): print(k,*[T[k][b] for b in B],len(G[k]))
print('1-5 cast, no way back up:')
for r in rows:
  if r[4].startswith('no way') and 1<=r[5]<6: print(' ',r)
