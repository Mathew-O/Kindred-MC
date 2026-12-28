import sys,re,collections,json
sys.path.insert(0,'.'); import missed_stuck as M
from pathlib import Path
from slowW import W
def norm(g):
  g=re.sub(r'^End: ','',g); g=re.sub(r'\(tried elsewhere.*?\)','',g); g=re.sub(r'-?\d+, -?\d+, -?\d+','#',g); return re.sub(r'\b\d+\b','N',g).strip()
_c={}
def lines(b,s):
  """[(tick, text)], a line's tick by the clock of missed_stuck.py, the lines of one second spread over it"""
  if (b,s) in _c: return _c[b,s]
  d=Path(f'../a/{b}/{s}/{s}'); r=json.load(open(d/'eval-result.json')); raw=[];day=0;last=0
  for l in open(d/'console.txt',errors='replace'):
    m=re.match(r'\[(\d+):(\d+):(\d+)\] \[[^\]]*\]:? ?(?:\(\w+\) )?(.*)',l)
    if not m: continue
    t=int(m[1])*3600+int(m[2])*60+int(m[3])+day
    if t<last-40000: day+=86400;t+=86400
    last=t; raw.append((t,m[4]))
  at=M.clock(raw,r['ticksRun']); n=collections.Counter(t for t,_ in raw); k=collections.Counter(); out=[]
  for t,x in raw: out.append((at(t)+(at(t+1)-at(t))*k[t]/n[t],x)); k[t]+=1
  _c.clear(); _c[b,s]=(out,r); return out,r
def goals(b,s,p):
  L,_=lines(b,s); return [(t,norm(m[5]),(int(m[2]),int(m[3]),int(m[4])),m[5]) for t,x in L for m in [M.GOAL.match(x)] if m and m[1]==p]
def spend(G,a,b):
  v=collections.Counter();n=collections.Counter()
  for (t,g,*_),(u,*_) in zip(G,G[1:]+[(b,)]):
    x=max(0,min(u,b)-max(t,a))
    if x>0: v[g]+=x; n[g]+=1
  return v,n
if __name__=='__main__':
  for s,p,T in W:
    G=goals('c17',s,p); L,r=lines('c17',s); st=[q['tick'] for q in r['players'][p]['stuck']]; v,n=spend(G,T,T+3600); P=[q for t,_,q,_ in G if T<=t<T+3600]
    print(f"\n## {s} {p} {T} spell {T+3600 in st} box",[max(q[k] for q in P)-min(q[k] for q in P) for k in range(3)] if P else '','at',P[0] if P else '')
    for g,x in v.most_common(6): print('   ',round(x),'x',n[g],g[:104])
    got=collections.Counter(re.sub(r'.*picked up \d+ (?:minecraft:)?','',x)[:22] for t,x in L if T<=t<T+3600 and x.startswith(p+' picked up')); print('    got',dict(got.most_common(6)))
    a=[]
    for t,g,q,_ in G:
      if T+3600<=t<T+9600 and (not a or a[-1][1][:34]!=g[:34]): a.append((round(t-T-3600),g[:70]))
    print('    then',a[:5])
