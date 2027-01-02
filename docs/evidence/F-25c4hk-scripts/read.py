"""The joint gate's stopped scenes, play by play: what the ticks went into, cells cleared more than once, casts, sites given up, F-25c4hk's lines."""
import gzip,re,glob,collections,sys
import xml.etree.ElementTree as ET
RUN='52213739983'
FAM=[('clear',r'Cast: clear'),('drain',r'let the water drain|block the standing water'),('step closer',r'Cast: step closer|Cast: over to|stand in front|dig back|dig along'),('out of the water',r'Get out of the water'),('drop surplus',r'Drop surplus|inventory full'),('corner, mould, cast',r'Cast: (corner|mould)|Cast obsidian'),('look for lava',r'lava'),('wait',r'waiting for a feasible'),('try elsewhere',r'no progress here|elsewhere, toward')]
def fam(x): return next((n for n,p in FAM if re.search(p,x)),'else')
def play(f):
  L=[l.rstrip('\n') for l in gzip.open(f,'rt',errors='replace') if '(Kindred)' in l]; L=[re.sub(r'^.*?\(Kindred\) ','',l) for l in L]
  T=[(i,int(m[1])) for i,l in enumerate(L) for m in [re.search(r'asked again at tick (\d+)|WAITING \S+ at .*? tick (\d+)',l)] if m and m[1]]
  if not T: return None
  import bisect
  I=[a for a,_ in T]
  def tick(i):
    k=bisect.bisect_left(I,i)
    if k==0: return T[0][1]
    if k==len(I): return T[-1][1]
    (a,x),(b,y)=T[k-1],T[k]; return x+(y-x)*(i-a)/(b-a)
  G=[(tick(i),m[1],m[2]) for i,l in enumerate(L) for m in [re.match(r'\S+ goal at (-?\d+ -?\d+ -?\d+): (.*)',l)] if m]
  sp=collections.Counter(); 
  for (t,_,x),(u,_,_) in zip(G,G[1:]+[(T[-1][1],'','')]): sp[fam(x)]+=u-t
  clr=collections.Counter(m[1] for l in L for m in [re.match(r'\S+ native_break COMPLETED .*Cast: clear (-?\d+, -?\d+, -?\d+)',l)] if m)
  cast=sum('native_cast COMPLETED' in l for l in L); reach=[l for l in L if 'F-25c4hk reach' in l]
  give=[m[1]+(' reach' if 'reach' in l else ' '+l[-60:]) for l in L for m in [re.search(r'gives up the frame site at (-?\d+, -?\d+, -?\d+)',l)] if m]
  other={k:sum(k in l for l in L) for k in('F-25c4hp','F-25c4hq','F-25c4hs','F-25c4hk back','F-25c4hk lets','F-25c4gb','F-25c4du2')}
  end=[l for l in L if re.match(r'Replay \d+ of',l)][-1:] ; sites={re.search(r'its frame at (-?\d+, -?\d+, -?\d+)',l)[1] for l in reach}
  return dict(sp={k:round(v) for k,v in sp.items()},cells=len(clr),again=sum(n>1 for n in clr.values()),most=max(clr.values(),default=0),cast=cast,reach=len(reach),sites=len(sites),give=give,other={k:v for k,v in other.items() if v},end=re.sub(r'Replay \d+ of \S+: ','',end[0])[:90] if end else '?',ticks=round(T[-1][1]-T[0][1]),last=[re.sub(r' \(tried.*','',x)[-60:] for _,_,x in G[-3:]])
if __name__=='__main__':
  for S in sys.argv[1:]:
    for side in('branch','main'):
      P=[play(f) for f in sorted(glob.glob(f'paired-alone-{side}-*-{RUN}/{S}.*.log.gz'))]; P=[p for p in P if p]
      print(f'## {S} {side}: {len(P)} plays'); A=collections.Counter()
      for p in P: A.update(p['sp'])
      print('  mean ticks by step:',{k:round(v/len(P)) for k,v in A.most_common()},'of',round(sum(p['ticks'] for p in P)/len(P)))
      for p in P: print('  cast',p['cast'],'cells',p['cells'],'twice+',p['again'],'most',p['most'],'reach',p['reach'],'frames',p['sites'],'gave up',p['give'],p['other'],'|',p['end'],'|',p['last'][-1])
