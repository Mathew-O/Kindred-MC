import re,collections,sys
for f in ('c76.log','c15.log'):
  cur=None; g=collections.defaultdict(collections.Counter); d=collections.defaultdict(collections.Counter); names={}
  for l in open(f,errors='replace'):
    m=re.search(r'SLATE slate-c\d\d-(\S+) (\d) (\d+) ',l)
    if m: cur=(m[1],m[2]); continue
    if not cur or cur[1]!='1': continue
    m=re.search(r'\) R[0-9a-f]+_1 goal at -?\d+ -?\d+ -?\d+: (.*)',l)
    if m: g[cur][re.sub(r'-?\d+','N',m[1])[:130]]+=1; continue
    m=re.search(r'\) (.*)',l)
    if m and re.search(r'R[0-9a-f]+_1',l) and re.search(r'BLOCKED|FAILED|refus|no way|No walk|gave up|waits|wait',l): d[cur][re.sub(r'-?\d+','N',re.sub(r'R[0-9a-f]+_1','P',m[1]))[:170]]+=1
  for k in g:
    if any(x in k[0] for x in sys.argv[1:]):
      print('##',k[0]); 
      for a,n in g[k].most_common(5): print('  ',n,a)
      for a,n in d[k].most_common(4): print('   -',n,a)
