import glob,re,collections,xml.etree.ElementTree as E
W=("burned to","went up in flames","walked into fire","fireballed","blaze","ghast")
def runs(side):
  o=[]
  for f in sorted(glob.glob(f'paired-run-{side}-*/*.xml')):
    r={}
    for t in E.parse(f).iter('testcase'):
      n=t.get('name')
      if n.startswith('corpus.') and 'spacer' not in n:
        x=t.find('failure'); r[n[7:].split(' ')[0]]=None if x is None else (x.get('message') or x.text or '')
    o.append((f,r))
  return o
B,M=runs('branch'),runs('main')
def own(v):
  m=re.search(r'Replay 1: (.*?); died again',v or ''); return m[1] if m else None
def kind(v):
  d=own(v)
  if not d: return None if v is None else 'stuck/other'
  d=re.sub(r'^\S+ ','',d); return d
def isfire(v):
  d=(own(v) or '').lower(); return d and 'lava' not in d and not any(w in d for w in('zombie','skeleton','drown','spider','creeper','piglin','hoglin','magma','warden','witch','slime','fell','impaled')) and any(w in d for w in W)
if __name__=='__main__':
  c=collections.defaultdict(lambda:[[],[]])
  for i,S in enumerate((B,M)):
    for f,r in S:
      for k,v in r.items():
        if isfire(v): c[k][i].append(kind(v))
  print(len(B),len(M),sum(len(v[0]) for v in c.values()),sum(len(v[1]) for v in c.values()))
  for k,v in sorted(c.items(),key=lambda x:len(x[1][1])-len(x[1][0])):
    fb=sum(r[k] is not None for _,r in B); fm=sum(r.get(k) is not None for _,r in M)
    print(k,'fire',len(v[0]),len(v[1]),'fails',fb,fm,collections.Counter(v[0]).most_common(3),collections.Counter(v[1]).most_common(2))
    if abs(len(v[0])-len(v[1]))>=4: print('   all: branch',collections.Counter(kind(r[k]) for _,r in B).most_common(6),'\n   main',collections.Counter(kind(r.get(k)) for _,r in M).most_common(6))
