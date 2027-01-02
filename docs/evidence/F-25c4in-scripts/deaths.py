"""Groups the deaths of SEED.json (eval results) with SEED.txt (consoles) and writes deaths.json: run in their folder. Stdlib."""
import json,re,collections
S='101 202 20261030 303 31102026 404 505 606 707 8675309'.split(); rows=[]
for s in S:
    J=json.load(open(s+'.json')); L=open(s+'.txt',errors='replace').read().splitlines()
    for k,p in J['players'].items():
        prev=None
        for d in p['deaths']:
            n=p.get('name',k); t=d['tick']
            l=[x for x in L if re.search(r'\]: %s died at %d, %d, %d: '%(n,d['x'],d['y'],d['z']),x)]
            x=l[0] if l else ''
            g=lambda r:(re.search(r,x) or [None,None])[1]
            rows.append(dict(seed=s,who=n,tick=t,dim=d['dimension'].split(':')[1][4:] if 'nether' in d['dimension'] else 'over',cause=re.sub(r'^\w+ ','',d['cause']),since=None if prev is None else t-prev,arm=int(g(r'armour (\d+)') or -1),hun=int(g(r'hunger (\d+)') or -1),night=', night' in x,sh='a shield' in x,goal=g(r'in "([^"]*)"'),do=g(r'doing "([^"]*)"')))
            prev=t
json.dump(rows,open('deaths.json','w'))
ov=[r for r in rows if r['dim']=='over']; ne=[r for r in rows if r['dim']!='over']
print(len(rows),len(ov),len(ne)); print('keys',list(d.keys()))
def c(rs,f): print(collections.Counter(f(r) for r in rs))
print('over later',sum(r['since'] is not None for r in ov),'of',len(ov),'armour 0',sum(r['arm']==0 for r in ov),'later&0',sum(r['arm']==0 and r['since'] is not None for r in ov))
L0=[r for r in ov if r['arm']==0 and r['since'] is not None]
for r in L0: print(r['seed'],r['who'],r['tick'],'since',r['since'],'hun',r['hun'],'night' if r['night'] else 'day','sh' if r['sh'] else '-',r['cause'][:30],'|',r['do'][:40])
print('--over with armour'); 
for r in ov:
    if r not in L0: print(r['seed'],r['who'],r['tick'],r['since'],'arm',r['arm'],'hun',r['hun'],r['cause'][:30],'|',r['do'][:40])
print('--nether')
for r in ne: print(r['seed'],r['who'],r['tick'],r['since'],'arm',r['arm'],'hun',r['hun'],r['cause'][:45],'|',r['do'][:30])
