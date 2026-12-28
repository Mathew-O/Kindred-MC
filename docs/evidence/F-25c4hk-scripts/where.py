import gzip,re,collections,xml.etree.ElementTree as ET
RUN='52213739983'
def res(side,i):
  o={}
  for c in ET.parse(f'paired-run-{side}-{i}-{RUN}/results-{i}.xml').getroot().iter('testcase'):
    if '.spacer.' not in c.get('name'): o[c.get('name')]=(c.find('failure').get('message') if c.find('failure') is not None else '')
  return o
A=collections.defaultdict(collections.Counter); C=collections.defaultdict(set)
for i in(1,2,3):
  L=[l for l in gzip.open(f'paired-run-branch-{i}-{RUN}/results-{i}.log.gz','rt',errors='replace')]; nm={}; last=None
  for l in L:
    m=re.search(r'Replay \d+ of (\S+): made in',l); last=m[1] if m else last
    m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
    if m: nm[last]=m[1]
  for l in L:
    if 'F-25c4hk reach' in l:
      p=re.search(r'reach: (\S+) at',l)[1]; A[nm.get(p,p)][i]+=1; C[nm.get(p,p)].add(re.search(r'its frame at ([^,]*, [^,]*, [^,]*),',l)[1])
R={(s,i):res(s,i) for s in('branch','main') for i in(1,2,3)}
for sc,c in A.items():
  f={s:[next((v[-150:] for k,v in R[s,i].items() if k.endswith(sc)),'?') for i in(1,2,3)] for s in('branch','main')}
  print(sc,dict(c),'failed branch',sum(bool(x) for x in f['branch']),'main',sum(bool(x) for x in f['main']))
