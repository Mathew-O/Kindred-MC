import re,sys,json
# whether each stand a player had is "sheltered" by the code's own rule, from a kept replay: roof (no open sky) and feet < top-2 (leaves not counted)
d=sys.argv[1]; j=json.load(open(d+'/replay.json')); o=j['origin']; W={}
for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([\w]+)',open(d+'/replay.snbt').read()): W[tuple(int(v)+o[i] for i,v in enumerate(m.groups()[:3]))]=m[4]
H=j['size'][1]; soft={'air','short_grass','tall_grass','fern','large_fern','water','cave_air','torch','wall_torch','snow','dandelion','poppy','bamboo'}
def col(x,z): return {y:W.get((x,y,z),'-') for y in range(o[1],o[1]+H)}
def top(x,z): return max((y+1 for y,b in col(x,z).items() if b not in soft and b!='-' and 'leaves' not in b),default=None)
for a in sys.argv[2:]:
    x,y,z=map(int,a.split(',')); c=col(x,z); t=top(x,z)
    print(a,'top',t,'sheltered-depth',None if t is None else y<t-2,'| from feet up:',[c.get(k,'?') for k in range(y,y+7)],'below:',[c.get(k,'?') for k in range(y-1,y-6,-1)])
print('box',o,j['size'],'tick',j['tick'],j['stage'][:80])
