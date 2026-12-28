import pickle,collections,statistics as S,sys
R=pickle.load(open('why.pkl','rb')); E=[q for q in R if q['pts']==0]
LIM={'full','teammate short','stop over','early over','resting','the last two left'}
md=lambda v:round(S.median(v)) if v else None
print('108:',len(E),'first lives',sum(q['lives']==1 for q in E))
print('never any food in that life',sum(q['max']==0 and not q['gotpts'] for q in E),'most points held',sorted(collections.Counter(0 if q['max']==0 else 1 if q['max']<12 else 12 if q['max']<24 else 24 for q in E).items()))
print('points picked up in the life, middle',md([q['gotpts'] for q in E]),'; meals, middle',md([len(q['eats']) for q in E]))
print('empty since, ticks before going in, middle',md([q['t']-q['empty_since'] for q in E if q['empty_since']]))
c=collections.Counter(); g=collections.defaultdict(set)
for q in E:
  for t,n,w,k in q['lim']: c[w]+=1; g[w].add(id(q))
print('stocking stops in those lives, by what ended them:'); [print('  ',w,n,'stops',len(g[w]),'trips') for w,n in c.most_common()]
print('any stop',sum(bool(q['stops']) for q in E),'; any kill',sum(bool(q['kills']) for q in E))
print('trips with a stop ended by a limit of ours and three or more of a kind in sight at the last strike:')
for w in sorted(LIM): print('  ',w,sum(any(x[2]==w and (x[3] or 0)>=3 for x in q['lim']) for q in E),'| two or more',sum(any(x[2]==w and (x[3] or 0)>=2 for x in q['lim']) for q in E),'| any count',sum(any(x[2]==w for x in q['lim']) for q in E))
def lastlim(q):
  z=[x for x in q['lim']]; return z[-1] if z else None
print('any limit, 3+:',sum(any(x[2] in LIM and (x[3] or 0)>=3 for x in q['lim']) for q in E))
print('the last stop of the life:',collections.Counter((lastlim(q)[2]) if lastlim(q) else 'none' for q in E).most_common())
print('the last stop ended by a limit with 3+:',collections.Counter(lastlim(q)[2] for q in E if lastlim(q) and lastlim(q)[2] in LIM and (lastlim(q)[3] or 0)>=3))
print('kills with 3 or more left in sight, trips',sum(any(k[2]>=4 for k in q['kills']) for q in E))
d=[x for q in E for x in q['down']]; print('bag went down',len(d),'times, points',sum(x[1] for x in d),'with a meal by it',sum(x[1] for x in d if x[2]),'without',sum(x[1] for x in d if not x[2]))
print('holds',collections.Counter(' '.join(q['hold'][-1][1][0].split()[:12])[:70] if q['hold'] else 'none' for q in E).most_common(14))
f=collections.Counter()
for q in E: f.update(set(q['floor']))
print('floor lines, trips'); [print('  ',n,k) for k,n in f.most_common(16)]
if '-v' in sys.argv:
  for q in E: print(q['b'],q['s'],q['p'],round(q['t']),'life',q['lives'],round(q['t']-q['life']),'max',q['max'],'got',q['gotpts'],'meals',len(q['eats']),'stops',[(round(t-q['t']),n,w,k) for t,n,w,k in q['lim']][-5:])
