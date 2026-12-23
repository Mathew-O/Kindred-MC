"""One line a Nether visit: what it went in with, what it did, how it ended. nv.py <console>... [--md]. Reads consoles, and the death's replay.json when --replays DIR is given."""
import sys,glob,os,json
from rod import *
md='--md' in sys.argv; rep=None; a=[x for x in sys.argv[1:] if not x.startswith('--')]
if '--replays' in sys.argv: rep=a.pop(0)
C=Counter(); rows=[]
for f in a:
    L=load(f)
    for v in visits(f):
        w=v['who']; tk=v['tkf']; i0,i1=v['line'],v['endline']; seg=[(i,L[i]) for i in range(i0,i1+1) if w in L[i]]
        m=re.match(r'food (\d+), saturation ([\d.]+), food held (.*)',v['food']); food,sat,held=(m[1],m[2],m[3]) if m else ('?','?',v['food'])
        empty=held.strip() in('none','nothing','') 
        repeat=any(re.search(w+' died at',l) for l in L[:i0])
        arm=next((int(x[1]) for i,l in seg if (x:=re.search(r'armour (\d+)',l))),None)
        rods=sum(int(x[1]) for i,l in seg if (x:=re.search(w+r' picked up (\d+) minecraft:blaze_rod',l)))
        bl=sum(w+' fight starts with blaze' in l for i,l in seg)
        died=v['end'].startswith('died'); d=v.get('dline','')
        darm=re.search(r'armour (\d+)',d); sh='no shield' not in d if d else None
        near=[(i,l) for i,l in seg if w+' fight starts with' in l]
        gold=None
        if rep and died:
            s=v['seed']; t=v['endtick']
            for p in glob.glob(f'{rep}/{s}/{s}/replays/*/{w}-*/replay.json'):
                j=json.load(open(p))
                if j.get('kind')=='death' and abs(j['tick']-t)<=2: gold=sorted(set(re.findall(r'golden_(?:helmet|chestplate|leggings|boots)',str(j['inventory'])+str(j.get('equipment','')))))
        nogold=sum('no gold worn' in l for i,l in seg)
        r=dict(seed=v['seed'],who=w,n=v['n'],t=v['tick'],last=v['endtick']-v['tick'],food=food,sat=sat,held=held,empty=empty,repeat=repeat,arm=arm,rods=rods,bl=bl,knew=v.get('knew') is not None,end=re.sub(r'\b(Kindred|Echo|Sol) ','',v['end']),died=died,darm=int(darm[1]) if darm else None,sh=sh,gold=gold,nogold=nogold,lastf=near[-1][1] if near else '',piglf=[(tk(i),l) for i,l in near if 'piglin' in l],dline=d,t1=v['endtick'])
        rows.append(r)
if __name__=='__main__':
    for r in rows:
        C['visits']+=1
        for k in('empty','died','repeat','knew'): C[k]+=bool(r[k])
        C['empty & died']+=r['empty'] and r['died']; C['piglin']+=r['died'] and 'iglin' in r['end']; C['fought blaze']+=r['bl']>0; C['blaze fights']+=r['bl']; C['rods']+=r['rods']
        C['in 0']+=r['arm']==0; C['in 6+']+=(r['arm'] or 0)>=6; C['in 1-5']+=0<(r['arm'] or 0)<6; C['in ?']+=r['arm'] is None
        C['shield at death']+=bool(r['died'] and r['sh'])
        if md: print(f"| {r['seed']} {r['who']} {r['t']} | {'after a death' if r['repeat'] else 'first life'} | {r['food']} | {'**nothing**' if r['empty'] else r['held']} | {r['arm'] if r['arm'] is not None else '?'} | {'none' if r['gold']==[] else r['gold'] or ('none' if r['nogold'] else '?')} | {'yes' if r['knew'] else 'no'} | {r['bl']} | {r['rods']} | {r['last']:,} | {r['end']} |")
        else: print(r['seed'],r['who'],r['n'],r['t'],r['last'],'food',r['food'],'EMPTY' if r['empty'] else r['held'],'rep' if r['repeat'] else 'first','arm',r['arm'],'->',r['darm'],'sh',r['sh'],'gold',r['gold'],r['nogold'],'bl',r['bl'],'rods',r['rods'],'|',r['end'])
    print(dict(C)); 
