from hd import *
import csv
USES=dict(wooden=59,stone=131,iron=250,golden=32,diamond=1561,netherite=2031)
rows=[]
for r in R:
    P=f"a/{r['b']}/{r['s']}/{r['s']}/replays/world/{r['p']}-{r['T']}/replay.json"; j=json.load(open(P)); at=[int(j['origin'][k]+j['at'][k]//1) for k in range(3)]
    inv=j['inventory']; inv=json.loads(inv) if isinstance(inv,str) else inv
    pk=[];blk=0;food=0;names=[]
    for e in inv:
        s=e['stack'];i=s['id'][10:];n=s.get('count',1);names.append(f'{i}x{n}')
        if i.endswith('_pickaxe'): pk.append((i[:-8],USES[i[:-8]]-s.get('components',{}).get('minecraft:damage',0)))
        if re.fullmatch('cobblestone|cobbled_deepslate|dirt|stone|granite|diorite|andesite|tuff|netherrack|blackstone|basalt|.*_planks|deepslate|calcite|sandstone',i): blk+=n
    # way-up line nearest before the threat
    w=[(t,l) for t,l in r['lines'] if 'way up: depth' in l]; ws=[x for x in w if x[0]<=r['start']] or w
    r.update(at=at,pk=pk,blk=blk,way=re.search(r'depth (\d+) from (.*?) at .*?; (.*?) first',ws[-1][1]).groups()+(ws[-1][0]-r['T'],) if ws else None,hp=j['health'],stage=j['stage'],inv=names,off=max(abs(at[k]-r['pos'][k]) for k in range(3)))
    # walked: goals since errand began, this spell's walk steps
    rows.append(r)
def kind(r): 
    g=r['g0'][3]; return 'own way back' if 'own way back' in g else 'back the way it came' if 'back the way' in g else 'to the wall' if 'to the wall' in g else r['c0']
if __name__=='__main__':
    print('by step before the threat: deaths, with a pickaxe, pickaxe and 16+ blocks')
    for b in('c72','c73','c74','all'):
        c=collections.Counter();pp=collections.Counter();q=collections.Counter()
        for r in rows:
            if b in(r['b'],'all'): k=kind(r);c[k]+=1;pp[k]+=bool(r['pk']);q[k]+=bool(r['pk']) and r['blk']>=16
        print(b,{k:(c[k],pp[k],q[k]) for k in c})
    for r in rows:
        if r['c0'] in('WALK','CUT') or r['c1'] in('WALK','CUT'): print(r['b'],r['s'],r['p'],r['T'],'|',kind(r),'>',r['c1'],'| foe',re.sub(r'^\w+ ','',r['cause'])[:34],'| Y',r['pos'][1],'hp%.1f'%r['hp'],'off',r['off'],'pick',r['pk'],'blocks',r['blk'],'| way',r['way'],'| threat',r['start']-r['T'],'| errand',(r['sets'][-1][0]-r['T']) if r['sets'] else None,'|',r['stage'][-60:])
