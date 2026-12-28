"""F-25c6k55: the tables of the page. summary.py OUT.json (offers.py's; e40c21 as batch e21)"""
import json,collections,sys
O=json.load(open(sys.argv[1]))
place=lambda o:o['batch']=='e21' and o['seed']=='202'
def cls(o):
    if o['end'].startswith('reached'): return 'reached'
    if o['end'].startswith('left') or o['end'] in('died','open'): return 'left for something else'
    n=o['noroute']
    if not n: return 'a walk, then cut'
    if min(x[0] for x in n)<=304: return 'shut in where it stood'
    if n[0][0]>=6000: return 'search ran out at 6000'
    return 'all its ground seen, more than 304'
def union(S,key=None):
    by=collections.defaultdict(list)
    for o in S: by[o['batch'],o['seed'],o['who']].append((o['t0'],o['next'],o['mins'],o['stuck']))
    T=St=0; det={}
    for k,v in by.items():
        v.sort(); e=-1; t=s=0
        g=collections.defaultdict(list)
        for a,z,m,st in v: g[z].append((a,m,st))   # windows ending at the same next step overlap: the longest holds all
        for z,w in g.items(): a=min(w); t+=a[1]; s+=a[2]
        det[k]=(round(t,1),round(s,1)); T+=t; St+=s
    return round(T,1),round(St,1),sorted(det.items(),key=lambda x:-x[1][0])[:7]
for t,S in (('ALL',O),('202 of e21',[o for o in O if place(o)]),('OUTSIDE',[o for o in O if not place(o)])):
    print('\n',t,len(S),collections.Counter(map(cls,S)))
    for b in('c18','c19','c20','e21'): print('  ',b,sum(o['batch']==b for o in S),dict(collections.Counter(cls(o) for o in S if o['batch']==b)))
    F=[o for o in S if o['end']=='not got back to']; print('  not got back:',len(F),'union min',union(F)); print('  seconds held by the walks themselves',sum((o['te']-o['t0'])/20 for o in F)/60,'min')
    d=[o for o in F if o['at'] and o['start'][1]-o['at'][1]<=-20]; print('  20+ under it',len(d),collections.Counter(map(cls,d)),'reached though deep',sum(cls(o)=='reached' and o['start'][1]-o['at'][1]<=-20 for o in S if o['at']))
    print('  first ask sizes',sorted(o['noroute'][0][0] for o in F if o['noroute']))
