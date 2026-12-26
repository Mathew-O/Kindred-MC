"""Minutes waited in nights with no bed in the team, after each loss of a bed: by where its carrier died."""
import csv,re,collections
NI=list(csv.DictReader(open('nights.csv'))); B=list(csv.reader(open('beds.csv')))[1:]
neth={(m[1],m[2],m[3],int(m[4])) for l in open('nether.out') for m in [re.match(r'(c7\d) (\d+) (\w+) (\d+) woke',l)] if m}
out=collections.Counter();n=collections.Counter();por=[]
for k in sorted({(r[0],r[1]) for r in B}):
    ev=sorted((int(r[3]),r[2],r[4]) for r in B if (r[0],r[1])==k)
    for r in NI:
        if (r['batch'],r['seed'])!=k or r['slept']=='True' or r['broken']=='True': continue
        if any(float(r[p+'_held'])>0.3 or float(r[p+'_down'])>0.3 for p in('Kindred','Sol','Echo')): continue
        last=[e for e in ev if e[0]<int(r['dusk']) and e[2] in('died holding',)]
        made=any(e[2]=='made' and e[0]<int(r['dusk']) for e in ev)
        w='before any bed' if not made else 'lost in the Nether' if last and (*k,last[-1][1],last[-1][0]) in neth else 'lost in the Overworld' if last else 'other'
        out[w,k[0]]+=float(r['wait_min']); n[w,k[0]]+=1
for w in ('before any bed','lost in the Nether','lost in the Overworld','other'): print(w,{b:(n[w,b],round(out[w,b])) for b in('c72','c73','c74')},round(sum(out[w,b] for b in('c72','c73','c74'))))
y=[int(m[1]) for l in open('nether.out') for m in [re.search(r'portal \(-?\d+, (-?\d+),',l)] if m]; print('portals below Y 0:',sum(v<0 for v in y),'of',len(y))
