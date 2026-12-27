import sys,glob,collections,json,random
sys.path.insert(0,'rf/tools/corpus');sys.path.insert(0,'pj2')
import paired as P
f=lambda s,i:glob.glob(f'armg/paired-run-{s}-{i}-*/results-{i}.xml')[0]
b=[P.outcomes(f('branch',i)) for i in(1,2,3)];m=[P.outcomes(f('main',i)) for i in(1,2,3)]
S=P.Sides(b,m);dead=lambda row:sum(o not in('pass','stuck') for o in row)
B=[dead(r) for r in S.branch];M=[dead(r) for r in S.main]
C='irn/companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus/'
J={}
for s in S.scenes:
    try: J[s]=json.load(open(C+s+'.json'))
    except FileNotFoundError: J[s]={}
print('scenes',len(S.scenes),'only',S.only); print('deaths with the set',sum(B),'main',sum(M),'ratio %.3f'%(sum(B)/sum(M)),'fewer p',P.stratified(M,B,3),'by run',[sum(r[s] not in('pass','stuck') for s in S.scenes) for r in b],[sum(r[s] not in('pass','stuck') for s in S.scenes) for r in m])
print('stuck',sum(o=='stuck' for r in S.branch for o in r),sum(o=='stuck' for r in S.main for o in r))
def part(nm,f):
    i=[k for k,s in enumerate(S.scenes) if f(J[s],s)]; x=sum(B[k] for k in i);y=sum(M[k] for k in i); print(nm.ljust(34),'scenes',len(i),'with',x,'main',y,'ratio %.2f'%(x/y if y else 0),'p %.4f'%P.stratified([M[k] for k in i],[B[k] for k in i],3))
inv=lambda j:json.loads(j['inventory']) if isinstance(j.get('inventory'),str) else j.get('inventory',[])
arm=lambda j:sum(1 for e in inv(j) if any(x in e['stack']['id'] for x in('_helmet','_chestplate','_leggings','_boots')) and 36<=e['slot']<=39)
hp=lambda j:j.get('health',99)
part('death scenes',lambda j,s:j.get('kind')=='death');part('bare as recorded',lambda j,s:'inventory' in j and arm(j)==0);part('some armour as recorded',lambda j,s:arm(j)>0)
for a,z in((0,6),(6,10),(10,14),(14,21)): part(f'health {a} to {z} as it begins',lambda j,s:a<=hp(j)<z)
part('Overworld',lambda j,s:j.get('dimension')=='minecraft:overworld');part('Nether',lambda j,s:j.get('dimension')=='minecraft:the_nether')
k1=S.kinds()
K=collections.Counter(o for r in S.branch for o in r);L=collections.Counter(o for r in S.main for o in r)
for k in sorted(set(K)|set(L),key=lambda k:-L[k]): print('  ',k,K[k],L[k])
