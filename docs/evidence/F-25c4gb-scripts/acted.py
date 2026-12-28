"""F-25c4gb's gate: the scenes in which any path of the change could act, and what they add to the excess."""
import gzip,re,collections,glob,sys
import xml.etree.ElementTree as ET
RUN='52172456295'
def fails(path):
  out={}
  for c in ET.parse(path).getroot().iter('testcase'):
    n=c.get('name')
    if 'spacer' in c.get('classname','') or '.spacer.' in n: continue
    out[n]=c.find('failure') is not None
  return out
TR={'own line':r'F-25c4gb','mend':r'Cast: mend ','cleared for a mould':r'for a mould','refused, no face':r'No reachable face to pour against'}
CAST=re.compile(r'Cast: (corner|mould|clear|step closer|stand in front|dig along|dig back|let the water|mend)|Cast obsidian|native_cast')
res={}; acted=collections.defaultdict(lambda:collections.defaultdict(collections.Counter)); castsc=collections.defaultdict(set)
for side in('branch','main'):
  for i in range(1,7):
    d=f'paired-run-{side}-{i}-{RUN}/results-{i}'
    res[side,i]=fails(d+'.xml'); name={}; last=None; un=0
    L=[l for l in gzip.open(d+'.log.gz','rt',errors='replace')]
    for l in L:
      m=re.search(r'Replay \d+ of (\S+): made in',l)
      if m: last=m[1]
      m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
      if m and last: name[last]=m[1]
    for l in L:
      m=re.search(r'\b(R[0-9a-f]{7}_\d)\b',l)
      if not m: continue
      for k,p in TR.items():
        if re.search(p,l):
          if m[1] in name: acted[k][name[m[1]]][side,i]+=1
          else: un+=1
      if CAST.search(l) and m[1] in name: castsc[name[m[1]]].add((side,i))
    if un: print('unnamed',side,i,un)
def rate(sc):
  f={s:[] for s in('branch','main')}
  for (s,i),r in res.items():
    f[s].append(sum(v for n,v in r.items() if any(n.endswith(x) for x in sc)))
  return f
allf={s:[sum(res[s,i].values()) for i in range(1,7)] for s in('branch','main')}
print('scenes',len(res['branch',1]),'fails',allf,'excess over six',sum(allf['branch'])-sum(allf['main']))
A=set()
for k in TR:
  print(f'-- {k}: {len(acted[k])} scenes')
  for sc,c in sorted(acted[k].items()):
    A.add(sc); r=rate([sc]); print('  ',sc,{f'{s[0]}{i}':n for (s,i),n in sorted(c.items())},'failed branch',sum(r['branch']),'main',sum(r['main']))
r=rate(A); print('ACTED OR COULD',len(A),'scenes; failures branch',sum(r['branch']),'main',sum(r['main']))
r=rate(set(castsc)); print('EVERY SCENE AT ITS FRAME',len(castsc),'failures branch',sum(r['branch']),'main',sum(r['main']))
