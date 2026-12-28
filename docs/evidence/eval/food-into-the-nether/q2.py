import pickle,collections,math
R=pickle.load(open('why.pkl','rb'))
import re
first={}
for q in sorted(R,key=lambda q:q['t']):
  k=(q['b'],q['s'],q['p'])
  if q['fort'] and k not in first: first[k]=q; q['new']=True
  else: q['new']=False
def say(n,A):
  N=[q for q in A if q['new']]
  later=lambda q:[z for z in R if (z['b'],z['s'],z['p'])==(q['b'],q['s'],q['p']) and z['t']>q['t'] and z['fort']]
  print(n,len(A),'home',sum(q['how']=='home' for q in A),'died',sum(q['how']=='died' for q in A),'within 200 ticks home',sum(q['how']=='home' and q['end']-q['t']<=200 for q in A),'within 1200',sum(q['how']=='home' and q['end']-q['t']<=1200 for q in A),'known before',sum(bool(q['fort']) and not q['new'] for q in A),'found first',len(N),'and gone to again',sum(bool(later(q)) for q in N))
  return N
E=[q for q in R if q['pts']==0]; A=[q for q in E if q['food']<=13]
for n,Z in(('empty, bar <=13',A),('empty, bar 14+',[q for q in E if q['food']>13]),('1-11',[q for q in R if 0<q['pts']<12]),('12+',[q for q in R if q['pts']>=12])):
  for q in say(n,Z):
    if n.startswith('empty'):
      z=[z for z in R if (z['b'],z['s'],z['p'])==(q['b'],q['s'],q['p']) and z['t']>q['t'] and z['fort']]
      print('    ',q['b'],q['s'],q['p'],round(q['t']),q['food'],q['how'],round(q['end']-q['t']),'found after',round(q['fort']-q['t']),'at',q['fortat'],'blaze',q['blaze'],'| later',[(round(v['t']),v['fortat'],v['how'],v['took']['blaze_rod']) for v in z])
B={'netherrack','cobbled_deepslate','cobblestone','dirt','basalt','gravel','tuff','andesite','granite','smooth_basalt','soul_sand','soul_soil','diorite','sand','blackstone','nether_wart_block','warped_wart_block','crafting_table','furnace','water_bucket','bucket','stone_sword','stone_pickaxe','arrow','bone','crimson_roots','warped_roots','crimson_stem','coal','flint','leather','nether_bricks','stick'}
H=[q for q in A if q['how']=='home']
u=[(q['b'],q['s'],q['p'],round(q['t']),{k:v for k,v in q['took'].items() if k not in B}) for q in H if any(k not in B for k in q['took'])]
print('home with something but blocks, tools it had and odds:',len(u),u); print('home with nothing picked up at all',sum(not q['took'] for q in H),'hungrier or same',sum(q['hfood']<=q['food'] for q in H),'fuller',[(q['food'],q['hfood']) for q in H if q['hfood']>q['food']],'food in bag',sum(q['hheld']!='none' for q in H))
# next: after coming home, what then: next crossing's points, or death
c=collections.Counter()
for q in H:
  z=[v for v in R if (v['b'],v['s'],v['p'])==(q['b'],q['s'],q['p']) and v['t']>q['end']]
  c['no more crossing' if not z else 'next with food' if z[0]['pts'] else 'next empty again']+=1
print(c)
print('deaths of the 15:'); [print('  ',q['b'],q['s'],q['p'],round(q['end']-q['t']),re.sub(r'\(tick.*','',q['died'])[:130]) for q in A if q['how']=='died']
print('armour, food<=13 died',sum(q['how']=='died' for q in A)/ (sum(q['end']-q['t'] for q in A)/72000))
