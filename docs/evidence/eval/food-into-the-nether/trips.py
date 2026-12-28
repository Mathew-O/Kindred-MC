"""Every crossing from the Overworld in fifty games, with the bag it says at the portal, the life it was in, and how it ended. Kept as trips.pkl for the rest."""
from slow2 import *
import pickle
P={'beef':(3,8),'porkchop':(3,8),'mutton':(2,6),'chicken':(2,6),'rabbit':(3,5),'cod':(2,5),'salmon':(2,6),'potato':(1,5)}
O={'bread':5,'apple':4,'golden apple':4,'enchanted golden apple':4,'carrot':3,'golden carrot':6,'baked potato':5,'beetroot':1,'melon slice':2,'sweet berries':2,'glow berries':2,'cookie':2,'pumpkin pie':8,'mushroom stew':6,'rabbit stew':10,'beetroot soup':6,'dried kelp':1,'tropical fish':1,'rotten flesh':4,'cooked salmon':6,'cooked cod':5,'suspicious stew':6,'honey bottle':6,'chorus fruit':4}
def points(h):
  if h=='none': return 0
  n=0
  for q in h.split(', '):
    c,i=q.split(' ',1); c=int(c)
    if i.startswith('cooked ') and i[7:] in P: n+=c*P[i[7:]][1]
    elif i in P: n+=c*P[i][0]
    elif i in O: n+=c*O[i]
    else: print('unknown food',i)
  return n
X=re.compile(r'(\w+) steps through the portal from (\w+): food (\d+), saturation ([\d.]+), food held (.*?) \(F-25c6j\), health (-?[\d.]+), armour (\d+) piece\(s\) (\d+) point\(s\), (.*)')
def run():
  T=[]
  for b in('c16a','c16b','c17','c18','c19'):
    for d in sorted(Path('../a/'+b).iterdir()):
      if not (d/d.name/'eval-result.json').exists(): continue
      L,r=lines(b,d.name); end=L[-1][0]
      for p in('Echo','Sol','Kindred'):
        own=[(t,x) for t,x in L if x.startswith(p+' ')]; life=0; lives=1; cur=None
        for t,x in own:
          if ' died at ' in x and not x.startswith(p+' died at the'):
            if cur: cur.update(end=t,how='died',died=x); T.append(cur); cur=None
            life=t; lives+=1; continue
          m=X.match(x)
          if not m: continue
          if m[2]=='overworld':
            if cur: cur.update(end=t,how='lost'); T.append(cur)
            cur=dict(b=b,s=d.name,p=p,t=t,food=int(m[3]),sat=float(m[4]),held=m[5],pts=points(m[5]),hp=float(m[6]),arm=int(m[8]),life=life,lives=lives,kit=m[9])
          elif m[2]=='the_nether' and cur: cur.update(end=t,how='home',hfood=int(m[3]),hheld=m[5],hhp=float(m[6]),back=x); T.append(cur); cur=None
        if cur: cur.update(end=end,how='in'); T.append(cur)
  pickle.dump(T,open('trips.pkl','wb')); return T
if __name__=='__main__':
  T=run(); print(len(T))
  import statistics as S
  print('points trips home died in lost hours deaths/h median'); 
  for n,a,z in(('0',0,0),('1-11',1,11),('12-23',12,23),('24-39',24,39),('40+',40,999)):
    for f in(None,1):
      A=[q for q in T if a<=q['pts']<=z and (f is None or q['lives']==1)]
      if not A: continue
      h=sum(q['end']-q['t'] for q in A)/72000; k=[sum(q['how']==w for q in A) for w in('home','died','in','lost')]
      print(n,'first lives' if f else 'all',len(A),*k,round(h,1),round(k[1]/h,2),round(S.median(q['end']-q['t'] for q in A)),'armour',round(S.mean(q['arm'] for q in A),1))
