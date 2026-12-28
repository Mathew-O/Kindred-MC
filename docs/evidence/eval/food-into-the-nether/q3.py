"""Hazard by the bag, the first ten minutes apart, the longest trips left out, shuffled within batch and kind of life; stages reached by the bag."""
import pickle,collections,random,statistics as S
R=pickle.load(open('why.pkl','rb')); H=72000
G=[('0',0,0),('1-11',1,11),('12-23',12,23),('24-39',24,39),('40+',40,999)]
def haz(A,cap=None):
  h=sum(min(q['end']-q['t'],cap or 1e9) for q in A)/H; d=sum(q['how']=='died' and (not cap or q['end']-q['t']<=cap) for q in A); return d,h,d/h if h else 0
print('points | trips | all: deaths hours rate | first 10 min | first 5 min | without the 3 longest | fortress seen new | known or seen | blaze | rod | home')
for n,a,z in G:
  A=[q for q in R if a<=q['pts']<=z]; B=sorted(A,key=lambda q:q['t']-q['end'])[3:]
  f=lambda x:'%d/%.1f=%.2f'%x
  print(n,len(A),f(haz(A)),f(haz(A,12000)),f(haz(A,6000)),f(haz(B)),sum(q['fort'] is not None and not False for q in A),sum(q['blaze'] for q in A),sum(q['took']['blaze_rod']>0 for q in A),sum(q['how']=='home' for q in A))
def test(X,Y,cap=None,n=5000):
  o=haz(X,cap)[2]-haz(Y,cap)[2]; Z=collections.defaultdict(list)
  for q in X: Z[q['b'],q['lives']==1].append((q,1))
  for q in Y: Z[q['b'],q['lives']==1].append((q,0))
  c=0; random.seed(1)
  for _ in range(n):
    x=[];y=[]
    for v in Z.values():
      l=[k for _,k in v]; random.shuffle(l)
      for (q,_),k in zip(v,l): (x if k else y).append(q)
    c+=abs(haz(x,cap)[2]-haz(y,cap)[2])>=abs(o)-1e-12
  return round(o,2),c/n
E_=[q for q in R if q['pts']==0]; F=[q for q in R if q['pts']]; B24=[q for q in R if q['pts']>=24]; M=[q for q in R if 1<=q['pts']<24]
for n,x,y in(('empty v fed',E_,F),('24+ v 1-23',B24,M),('24+ v empty',B24,E_)):
  print(n,'all',test(x,y),'first 10 min',test(x,y,12000))
for b in('c16a','c16b','c17','c18','c19'): print(b,[(n,'%d/%.1f'%haz([q for q in R if q['b']==b and a<=q['pts']<=z])[:2]) for n,a,z in(('0',0,0),('1-23',1,23),('24+',24,999))])
print('turned home by the rule for food, of the homecomings',sum(q['how']=='home' and bool(q['homesaid']) for q in R),'of',sum(q['how']=='home' for q in R))
