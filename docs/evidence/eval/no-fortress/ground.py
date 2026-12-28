"""What Ground.java found, by step and seed: ground.py WORKDIR, after `java Ground SEED.bin SEED.txt SEED.out` for each (its classpath companion-core's)."""
import sys,json,glob,collections,statistics as S,math
B=sys.argv[1].rstrip('/')+'/'; M=json.load(open(B+'meta.json')); R={'/'.join(map(str,(r['batch'],r['seed'],r['player'],r['began']))):r for r in json.load(open(B+'t.json')) if not r['short']}
O=[]
for f in glob.glob(B+'*.out'):
  for l in open(f):
    a=l.strip().split('|'); m=M[a[0]]; O.append(dict(trip=m[0],seed=m[1],kind=m[2],step=m[3],p=m[5],t=m[4],ok=a[1]=='true',view=int(a[2]),over=int(a[3]),n=int(a[4]),ahead=int(a[5]),any=int(a[6]),reach=int(a[7]),out=int(a[8]),col=int(a[9]),oa=int(a[10]),on=int(a[11])))
def sh(A,f): return '%d/%d %.3f'%(sum(map(f,A)),len(A),sum(map(f,A))/max(1,len(A)))
for n,A in [('ALL search',O)]+[(k,[o for o in O if o['kind']==k]) for k in('Cut through','Make a way','Explore','Climb above','Look round')]+[('DIGGING',[o for o in O if o['kind'] in('Cut through','Make a way')])]:
  print(n,'| standing ok',sh(A,lambda o:o['ok']),'| SEEN+walk ahead>=16',sh(A,lambda o:o['ahead']>=16),'| and 16 farther from portal',sh(A,lambda o:o['out']>=16),'| any way seen+walk',sh(A,lambda o:o['any']>=16),'| walk ahead seen or not',sh(A,lambda o:o['reach']>=16),'| three columns: stand',sh(A,lambda o:o['col']>=1),'reachable',sh(A,lambda o:o['col']==2),'| no view over 32',sh(A,lambda o:o['view']<=32),'| flood<=30',sh(A,lambda o:o['n']<=30))
D=[o for o in O if o['kind'] in('Cut through','Make a way')]
for st in sorted({(o['kind'],o['step']) for o in D}): A=[o for o in D if (o['kind'],o['step'])==st]; len(A)>20 and print(st,len(A),'ahead',sh(A,lambda o:o['ahead']>=16),'any',sh(A,lambda o:o['any']>=16))
for s in sorted({o['seed'] for o in D}): A=[o for o in D if o['seed']==s]; print(s,len(A),'ahead',sh(A,lambda o:o['ahead']>=16),'any',sh(A,lambda o:o['any']>=16),'noview',sh(A,lambda o:o['view']<=32))
# trips' middle
t=collections.defaultdict(list)
for o in D: t[o['trip']].append(o['ahead']>=16)
v=[sum(x)/len(x) for x in t.values() if len(x)>=10]; print('trips',len(v),'median share',round(S.median(v),2),'quartiles',[round(x,2) for x in S.quantiles(v,n=4)])

print('--- farther out by 16, in sight, any way / and not within 8 of where it has been')
for n,A in [('digging, all',D),('a block to clear, dig or bridge',[o for o in D if o['step'] in('clear','dig','bridge','stairs up','fill','pillar up')]),('its walks',[o for o in D if o['step'] in('advance','walk on','walk','step down')])]+[(k,[o for o in D if o['seed']==k]) for k in sorted({o['seed'] for o in D})]:
  print(n,len(A),'ahead',sh(A,lambda o:o['ahead']>=16),'ahead&out',sh(A,lambda o:o['out']>=16),'anyway&out',sh(A,lambda o:o['oa']>=16),'new',sh(A,lambda o:o['on']>=16),'any',sh(A,lambda o:o['any']>=16))
