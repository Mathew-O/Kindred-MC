import csv,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
N=('Kindred','Sol','Echo'); cache={}
for r in csv.DictReader(open('nights.csv')):
    if r['slept']=='True': continue
    hold=[p for p in N if float(r[p+'_held'])>0.3]
    if not hold or all(float(r[p+'_nether'])>=0.7 for p in hold): continue
    k=(r['batch'],r['seed'])
    if k not in cache: cache={k:load('../zom/d',*k)}
    L,tick=cache[k]; a,e=int(r['dusk']),int(r['end'])
    lo=next((i for i in range(len(L)) if tick(i)>=a),len(L)); hi=next((i for i in range(lo,len(L)) if tick(i)>=e),len(L))
    for p in hold:
        if float(r[p+'_nether'])>=0.7: continue
        c=collections.Counter();first=[];bl=collections.Counter();w=0
        for i in range(lo,hi):
            l=L[i]
            m=re.match(p+r' goal at -?\d+ (-?\d+) -?\d+: (.*)',l)
            if m:
                g=re.sub(r'-?\d+','#',re.sub(r' \(tried.*','',m[2]))[:62]; c[g]+=1
                if g not in first and len(first)<5: first.append(f'{tick(i)-a}@Y{m[1]} {g}')
            m=re.match(p+r' native_\w+ BLOCKED: (.*?)\[(.*(?:bed|Seal).*)\]',l)
            if m: bl[re.sub(r'-?\d+','#',m[1])[:50]]+=1
            if l.startswith(p+' native_wait COMPLETED [Wait for day'): w+=1
        print('##',*k,'night',r['night'],p,'waited',round(w/15,1),'min; first:',' | '.join(first)); print('     most:',c.most_common(3),'blocked',dict(bl))
