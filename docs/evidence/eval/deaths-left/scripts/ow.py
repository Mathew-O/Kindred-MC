from all import *
Z={(r['seed'],r['player'],int(r['tick'])):r for r in csv.DictReader(open('../gc/z.csv')) if r['batch']=='c74'}
H={(r['seed'],r['player'],int(r['tick'])):r for r in csv.DictReader(open('../hc/docs/evidence/eval/hungry-climb/deaths.csv')) if r['batch']=='c74'}
O=[r for r in R if r['dim']=='overworld' or not r['trip'] and r['dim']!='the_nether']
print(len(O),'zombie listed',sum((r['s'],r['p'],r['T']) in Z for r in O),'with trip',[(r['s'],r['p'],r['T']) for r in O if r['trip']])
for r in O:
    k=(r['s'],r['p'],r['T'])
    if k in Z: continue
    near=max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['sp'] if t>=r['start'] for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0)
    pick=any('pickaxe' in e['stack']['id'] for e in r['inv']); 
    print(*k,r['pos'],re.sub(r'^\w+ ','',r['cause'])[:60],'|',re.sub(r'; (?!doing).*','',re.sub(r'hunger','hun',r['info']))[:140],'| start',r['start'],'hp',r['hp'],'food',r['food'],'near',near,'since',r['since'],'|',r['work'][:80],'| hungry',H[k]['group'] if k in H else '-')
print('--- zombies'); 
for k,z in Z.items():
    print(*k,'Y',z['y'],z['tod'],z['cover'],'arm',z['armour'],'near',z['near'],'sees',z['sees'],'spell',z['spell'],'hp',z['hp_start'],'food',z['food'],'|',z['errand'][:70],'|',z['rows'],'| hungry',H[k]['group'] if k in H else '-','pick',H[k]['pickaxes_uses_left'] if k in H else '')
