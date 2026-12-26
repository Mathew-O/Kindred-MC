import sys
from cost import *
A=[('202','Kindred',140123),('20261030','Kindred',102987),('20261030','Echo',131341),('20261030','Echo',266679),('303','Kindred',109241),('303','Sol',268220),('303','Echo',162759),('31102026','Sol',174882),('404','Kindred',193994),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',110703),('707','Kindred',246960),('707','Kindred',274944),('707','Sol',29323),('707','Sol',180680),('707','Sol',203997),('707','Sol',226232),('8675309','Sol',196182)]
print('=G'); BL='cobble|^dirt|granite|diorite|andesite|tuff|netherrack|stone$|deepslate|planks|gravel'
q=collections.Counter()
for r in R:
    if key(r) in A:
        b=cnt(r,BL); d=re.search(r'doing "(.*?)" in "(.*?)"',r['info']); near8=max([sum(map(int,re.findall(r'=(\d+)',x))) for t,l in r['sp'] if t>=r['start'] for x in re.findall(r'mobs within 8 \{(.*?)\}',l)],default=0)
        low=min([hpof(l) for t,l in r['sp'] if t<=r['start']+5 and hpof(l) is not None][-1:] or [99])
        arm=int(re.search(r'armour (\d+)',r['info'])[1]); q['armour none']+=arm==0; q['one or none near']+=near8<=1; q['blocks 8+']+=b>=8; q['ending in a walk or fight']+=bool(re.search('Back off|Fight|Run|Climb|Explore|goto',d[1])); q['all three']+=near8<=1 and b>=8 and bool(re.search('Back off|Fight|Run|Climb|Explore|goto',d[1])); q['7 or less']+=low<=7.4
        print(*key(r),'blocks',b,'near8',near8,'arm',arm,'hp',low,'start',r['start'],'|',d[1][:45],'<',d[2][-50:])
print(q)
for k in [('707','Kindred',154657),('303','Sol',275168),('303','Kindred',127885)]:
    r=next(r for r in R if key(r)==k); L,tick=load('../gc/d','c74',k[0])
    x=[l for i,l in enumerate(L) if k[1] in l[:60] and r['T']-1200<=tick(i)<=r['T']]
    print(k,collections.Counter(re.sub(r'-?\d+(\.\d+)?','#',l)[:120] for l in x if re.search('CANCELLED|BLOCKED|feet',l)).most_common(6))
print('piglins',[(key(r),'gold ore told' , 0) for r in R if 'Piglin' in r['cause']])
for s,p in {(r['s'],r['p']) for r in R if 'Piglin' in r['cause']}:
    L,tick=load('../gc/d','c74',s); n=next((i for i,l in enumerate(L) if p+' steps through the portal from overworld' in l),0)
    print(s,p,'gold lines before first crossing',sum('gold_ore' in l and p in l[:60] for l in L[:n]),'all',sum(('gold_ore' in l or 'gold step' in l) and p in l[:60] for l in L[:n]))
