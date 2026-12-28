import json,collections,re
C=collections.Counter; S=[o for o in json.load(open('spells.json')) if o['what']!='had one after all']
def lack(bag):
    T,tb,pl,lo,st,stone=bag; w=pl+4*lo
    if stone<3: return 'stone too'
    if st<2 and w<2+(0 if tb else 4): return 'wood: sticks'+('' if tb else ' and a table')
    if not tb and w-(2 if st<2 else 0)<4: return 'a table alone'
    return 'nothing: it makes one'
T=C(); 
for o in S:
    long=o['still'][0]>=12000; o['long']=long
    tb,pl,lo,st=o['rk']; o['lack']=lack(o['bag']) if 'bag' in o else lack((0,tb,pl,lo,st,99)); o['src']='rec' if 'bag' in o else 'reck'
    o['dur']=o['end']-o['t']; T[o['b'],o['what']+(' + 10 min in one place' if long else '')]+=1
for b in('c18','c19','c20','c21'): print(b,sum(o['b']==b for o in S),{k[1]:v for k,v in sorted(T.items()) if k[0]==b})
print('how it began',C(o['how'] for o in S)); print('lack',C((o['lack'],o['src']) for o in S))
bad=[o for o in S if o['long'] or o['what']=='died']
print('bad',len(bad))
for o in bad:
    c=o['cross'] or {}
    print(o['b'],o['s'],o['p'],o['t'],o['how'],'|',o['what'],'%.1f min'%(o['dur']/1200),'still %.1f'%(o['still'][0]/1200),o['still'][1],'|',o['lack'],o['src'],o.get('bag',o['rk']),'| crossed',o['t']-c['t'] if c else None,'before; uses',c.get('uses'),'table',c.get('table'),'pl',c.get('pl'),'lo',c.get('lo'),'|',re.sub(r'^.*?: ','',o.get('line',''))[:60],'|',sorted(o.get('goals',{}).items(),key=lambda x:-x[1])[:3])
