# a stage from seed-built ground: mkstage.py NAME, by the table below
import json,sys,glob
import ground
class W(ground.World):
    pass
src=open('ground.py').read().replace("pal=[e['Name'].split(':')[1] for e in bs['palette']]","pal=[e['Name'].split(':')[1]+('{'+','.join(f'{a}:{b}' for a,b in sorted(e['Properties'].items()))+'}' if e.get('Properties') else '') for e in bs['palette']]")
ns={}; exec(src,ns); World=ns['World']
T={'echo-101':dict(seed='101',replay='zc20/101/101/replays/world/Echo-239235',o=(-112,27,-32),size=(51,40,41),at=(-83.8,49,-7.5),yaw=90.0,food=19,sat=1.8,hp=20.0,sel=0,back=511,
     blocks={(x,48,-8):'cobbled_deepslate' for x in range(-84,-65)},porkchop=2),
'echo-303':dict(seed='303',replay='zc21/303/303/replays/world/Echo-122280',o=(-264,27,-208),size=(48,36,43),at=(-238.7,40,-183.7),yaw=180.0,food=16,sat=0.0,hp=20.0,sel=3,back=518,
     blocks={(x,y+k,z):'air' for x,y,z in ((-236,37,-173),(-236,38,-173),(-236,39,-174),(-237,39,-174),(-237,39,-175),(-238,40,-175),(-238,40,-176),(-239,40,-177),(-239,40,-178)) for k in (0,1)})}
def make(name,out):
    c=T[name]; w=World('cubes/'+c['seed']); o=c['o']; s=c['size']; L=[]; pal=set(); n=0
    for x in range(s[0]):
        for y in range(s[1]):
            for z in range(s[2]):
                p=(o[0]+x,o[1]+y,o[2]+z); b=c['blocks'].get(p) or w.get(*p); assert b is not None,p
                if b.split('{')[0] in('air','cave_air','void_air'): continue
                b='minecraft:'+b; pal.add(b); L.append(f'{{pos: [{x}, {y}, {z}], state: "{b}"}}'); n+=1
    open(f'{out}/gametest/structure/f25c6w3/{name}.snbt','w').write('{\nDataVersion: 3955,\nsize: ['+', '.join(map(str,s))+'],\ndata: [\n'+',\n'.join(L)+'\n],\nentities: [],\npalette: [\n'+',\n'.join(f'"{b}"' for b in sorted(pal))+'\n]\n}\n')
    r=json.load(open(c['replay']+'/replay.json')); d=[a-b for a,b in zip(r['origin'],o)]
    r['memory']['known']={k:[[q[i]+d[i] for i in range(3)] for q in v] for k,v in r['memory']['known'].items()}
    r.update(origin=list(o),size=list(s),at=[c['at'][i]-o[i] for i in range(3)],yaw=c['yaw'],pitch=0.0,health=c['hp'],food=c['food'],saturation=c['sat'],selected=c['sel'],tick=r['tick']-c['back'],timeOfDay=(r['timeOfDay']-600)%24000,stage='STAGED from the seed',log=[])
    for q in r['inventory']:
        if q['stack']['id'].endswith('porkchop') and c.get('porkchop'): q['stack']['count']=c['porkchop']
    for q in r['inventory']: # the blows of the fight itself taken off what it wears
        if name=='echo-303' and q['slot'] in(37,38): q['stack']['components']['minecraft:damage']-=6
    json.dump(r,open(f'{out}/gametest/f25c6w3/{name}.json','w'))
    print(name,n,'blocks',sorted(pal))
make(sys.argv[1],'/home/user/pk3m/companion-server-adapter/src/gametest/resources/data/kindred_gametest')
