import re,sys,json,glob,collections
sys.path.insert(0,sys.argv[1]); 
soft={'short_grass','tall_grass','fern','large_fern','torch','wall_torch','snow','dandelion','poppy','bamboo','vine','lilac','water'}
wakes={}
for l in open(sys.argv[1]+'/wakes.txt'):
    m=re.match(r't (\d+) (\w+) (\d+) tod (\d+) waits (\d+) dig (\S+) pit (\S+) hostile (\S+) died (\S+)',l)
    if m: wakes.setdefault((m[1],m[2]),[]).append((int(m[3]),m.groups()[3:]))
c=collections.Counter(); 
for f in sorted(glob.glob('a*/*/replays/world/*/replay.json')):
    j=json.load(open(f))
    if j.get('kind')!='respawn' or 'overworld' not in j['dimension']: continue
    s=f.split('/')[1]; W={}
    for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([\w]+)',open(f[:-4]+'snbt').read()): W[tuple(map(int,m.groups()[:3]))]=m[4]
    x,y,z=[int(v) for v in j['at']]; below=W.get((x,y-1,z),'-')
    g=next((k for k in range(y-1,-1,-1) if (b:=W.get((x,k,z))) and b not in soft and 'leaves' not in b and 'log' not in b and 'mushroom' not in b),None)
    night=12600<=j['timeOfDay']<=22500
    t=j['tick']; w=next((v for a,v in wakes.get((s,j['player']),[]) if abs(a-t)<60),None)
    tree='leaves' in below or 'log' in below
    c['night' if night else 'day','tree' if tree else 'ground']+=1
    if night: print(s,j['player'],t,'tod',j['timeOfDay'],'at',[int(v)+o for v,o in zip(j['at'],j['origin'])],'on',below,'ground',None if g is None else y-1-g,'below |',dict(zip(('tod','waits','dig','pit','hostile','died'),w)) if w else None)
print(c)
