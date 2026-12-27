
from tl import load
SEEDS="101 202 303 404 505 606 707 8675309 20261030 31102026".split()
import collections,re
def kind(g):
    if re.search(r'(Climb (toward the surface|out|to the)|own way back)',g): return 'back' if 'back the way it came' in g else 'climb'
    if re.search(r'(Hunt |Approach (cow|pig|sheep|chicken|rabbit|mooshroom|goat|hoglin)|To where it last saw game|where it saw (animals|game)|Pick up food)',g): return 'hunt'
    if re.search(r'Explore.*(animals|food)',g): return 'look'
    return None
R=[];hours=0
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      sp=None
      def end():
          if sp: R.append(sp)
      pat=re.compile(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
      for i,l in enumerate(L):
          m=pat.match(l)
          if not m: continue
          t=tick(i)
          if t is None: continue
          k=kind(m[4])
          if k is None:
              if sp and t-sp['t1']>200: end();sp=None
              continue
          y=int(m[2])
          if not sp or t-sp['t1']>200:
              end(); sp=dict(b=b,s=s,p=p,t0=t,t1=t,y0=y,y1=y,hi=y,ch=0,cl=0,cb=0,k=None,g=None,xz=set(),pick=1)
          a=sp['g']; q='climb' if k in('climb','back') else k
          if a and a!=q:
              if {a,q}=={'climb','hunt'}: sp['ch']+=1
              if {a,q}=={'climb','look'}: sp['cl']+=1
          if sp['k'] and {sp['k'],k}=={'climb','back'}: sp['cb']+=1
          sp['k']=k; sp['g']=q; sp['t1']=t; sp['y1']=y; sp['hi']=max(sp['hi'],y); sp['xz'].add((int(m[1])//8,int(m[3])//8))
          if 'by hand' in m[4]: sp['pick']=0
      end()
def T(X): return f"{len(X):5} spells {sum(x['t1']-x['t0'] for x in X)/72000:6.2f} h  games {len({(x['b'],x['s']) for x in X}):2}  net rise {sum(x['y1']-x['y0'] for x in X)}"
print('all with a climb/hunt/look',T(R))
for n,f in {'climb<->hunt 6+':lambda x:x['ch']>=6,'climb<->look 6+':lambda x:x['cl']>=6,'either 6+ (sum)':lambda x:x['ch']+x['cl']>=6,
 'either 6+, stair<->back under 6':lambda x:x['ch']+x['cl']>=6 and x['cb']<6,'stair<->back 6+':lambda x:x['cb']>=6,'both':lambda x:x['cb']>=6 and x['ch']+x['cl']>=6}.items():
    X=[x for x in R if f(x)]; print(n,T(X)); print('    within two 8-block squares',T([x for x in X if len(x['xz'])<=2])); print('    and 1200 ticks or more',T([x for x in X if len(x['xz'])<=2 and x['t1']-x['t0']>=1200]))
X=sorted([x for x in R if x['ch']+x['cl']>=6],key=lambda x:-(x['ch']+x['cl']))[:14]
for x in X: print(x['b'],x['s'],x['p'],x['t0'],'ticks',x['t1']-x['t0'],'y',x['y0'],x['y1'],'hi',x['hi'],'hunt',x['ch'],'look',x['cl'],'back',x['cb'],'squares',len(x['xz']))
print('== hungry errand only: "hurt and out of food", hunt with the animal in sight <-> climb toward the surface')
Q=[];tot=0
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      pat=re.compile(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)'); sp=None
      for i,l in enumerate(L):
          m=pat.match(l)
          if m:
              g=m[4]
              if 'hurt and out of food' not in g: 
                  continue
              k='h' if re.search(r' - (Hunt|Approach) ',g) else 'c' if 'Climb toward the surface for food' in g else 'o'
              t=tick(i)
              if not sp or t-sp['t1']>200: sp=dict(b=b,s=s,p=p,t0=t,t1=t,n=0,k=None,ate=0,died=0,q=0,hc=[],lastbeef=0); Q.append(sp)
              if k!='o':
                  if sp['k'] and sp['k']!=k:
                      sp['n']+=1
                      if sp['k']=='h': sp['q']+= t-sp['th']<=40; sp['hc'].append(t)
                  sp['k']=k
              if k=='h': sp['th']=t
              sp['t1']=t
          elif sp and l.startswith(p+' ends its errand for food') and ': ate' in l: sp['ate']=1
          elif sp and l.startswith(p+' died at'):
              if tick(i)-sp['t1']<1200: sp['died']=1
              sp=None
W=[x for x in Q if x['q']]
def H(X): return f"{len(X)} spells, {sum(x['t1']-x['t0'] for x in X)/1200:.1f} player min, games {len({(x['b'],x['s']) for x in X})}, ate {sum(x['ate'] for x in X)}, died within a minute after {sum(x['died'] for x in X)}"
print('errand spells',H(Q)); print('with a hunt step',H([x for x in Q if 'th' in x])); print('hunt cut off by the climb within 40 ticks at least once',H(W)); print('  times',sum(x['q'] for x in W)); print('  6 turns or more',H([x for x in Q if x['n']>=6]))
for x in sorted(W,key=lambda x:-x['q'])[:14]: print(' ',x['b'],x['s'],x['p'],x['t0'],'ticks',x['t1']-x['t0'],'cut',x['q'],'turns',x['n'],'ate',x['ate'],'died',x['died'])
