"""Why the search gave a heading up, from the throwaway log of ticklog.patch: airturns.py LOG"""
import sys,re,collections
A=[m[1].split('|') for l in open(sys.argv[1],errors='replace') for m in [re.search(r'V4\|(.*)$',l.rstrip())] if m]
print(len(A),'headings given up'); passes=collections.defaultdict(list)
for a in A: passes[(a[0],a[1])].append(a)
P=[v for v in passes.values()]; boxed=[v for v in P if len(v)>=4 or len({x[3] for x in v})>=4]
print('passes',len(P),'by headings given up in one pass',collections.Counter(len(v) for v in P))
F=[a for a in A if a[2]=='0']; print('first of a pass',len(F),collections.Counter(a[5] for a in F).most_common(20)); print('on ground',collections.Counter(a[4] for a in F))
print('air: tunnel says',collections.Counter(re.sub(r'-?\d+, -?\d+, -?\d+','N',a[8])[:70] for a in F if a[5]=='in the air').most_common(8))
print('ground: ',collections.Counter((a[5],re.sub(r'-?\d+, -?\d+, -?\d+','N',a[8])[:60],a[6]!='0') for a in F if a[5]!='in the air').most_common(14))
print('by player',collections.Counter(a[0] for a in F))
real=[v[0] for v in P if len(v)<3 and v[0][2]=='0']; print('\nreal turns (another heading had a way)',len(real),collections.Counter(a[5] for a in real)); print(' by player',collections.Counter((a[0],a[5]) for a in real).most_common(20))
print(' air, by tunnel',collections.Counter(re.sub(r'-?\d+, -?\d+, -?\d+','N',a[8]).replace('NORTH','W').replace('EAST','W').replace('SOUTH','W').replace('WEST','W')[:50] for a in real if a[5]=='in the air')); b=[v for v in P if len(v)>=3]; print('boxed passes',len(b),collections.Counter(v[0][5] for v in b))
