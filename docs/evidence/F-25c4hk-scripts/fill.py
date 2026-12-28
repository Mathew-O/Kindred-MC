"""Sent out of the water on the way to one fill: from 'the water at X has not drained … filling it in' on, how often the player is sent out of the water before X is filled, the site given up or another site taken; and the ticks from the first to the last."""
from slow2 import *
import sys
P=('Echo','Sol','Kindred')
if __name__=='__main__':
  out=[];fills=0;tot=0
  for b in('c17','c18'):
    for d in sorted(Path(f'../a/{b}').iterdir()):
      s=d.name
      if not s.isdigit(): continue
      L,_=lines(b,s)
      for p in P:
        cur=None
        def close(why):
          global cur
        for t,x in L:
          if not x.startswith(p+' ') and not re.match(r'F-22c221: '+p,x): continue
          m=re.match(p+r' cast: the water at (-?\d+, -?\d+, -?\d+) has not drained',x)
          if m:
            fills+=1
            if cur and cur['at']==m[1]: continue
            if cur: out.append(cur)
            cur=dict(b=b,s=s,p=p,at=m[1],t=t,outs=[],end='another fill',steps=collections.Counter()); continue
          if not cur: continue
          g=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
          if 'gives up the frame site' in x or ('given up' in x and 'frame site' in x) or re.match(p+r' died',x): cur['end']='given up' if 'site' in x else 'died'; out.append(cur); cur=None; continue
          if re.match(p+r' native_place COMPLETED \[Cast: block the standing water at '+re.escape(cur['at']),x): cur['end']='filled'; out.append(cur); cur=None; continue
          if t-cur['t']>24000: cur['end']='a day'; out.append(cur); cur=None; continue
          if g:
            if 'Get out of the water' in g[4]:
              if not cur.get('w'): cur['outs'].append(t); cur['w']=True
            elif 'Cast' in g[4]: cur['w']=False; cur['steps'][re.sub(r'-?\d+','#',g[4].split(' - ')[-1])[:40]]+=1
            else: cur['w']=cur.get('w')
        if cur: cur['end']='the game ends'; out.append(cur)
  print('fills begun',fills,'spells',len(out),collections.Counter(o['end'] for o in out))
  five=[o for o in out if len(o['outs'])>=5]
  print('sent out five times or more at one fill:',len(five),'players',len({(o['b'],o['s'],o['p']) for o in five}),'games',len({(o['b'],o['s']) for o in five}),'minutes',round(sum(o['outs'][-1]-o['outs'][0] for o in five)/1200,1))
  h=collections.Counter(min(len(o['outs']),10) for o in out); print('times sent out, spells:',dict(sorted(h.items())))
  for o in sorted(out,key=lambda o:-len(o['outs']))[:12]:
    if o['outs']: print(o['b'],o['s'],o['p'],'at',o['at'],'tick',round(o['t']),'out',len(o['outs']),'over',round(o['outs'][-1]-o['outs'][0]),'ends',o['end'],dict(o['steps'].most_common(3)))
