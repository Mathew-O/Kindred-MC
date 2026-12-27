import re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
N=('Kindred','Sol','Echo')
for l in open('wool.out'):
    m=re.match(r'(\d+)\s*(c7\d) first sheep \((\d+)',l)
    if not m: continue
    s,b,a=m[1],m[2],int(m[3]); bed=re.search(r', bed (\w+), hunted',l)[1]
    L,tick=load('../zom/d',b,s); out=[]
    for win in (6000,24000):
        sight=0;killed=0;wool={p:collections.Counter() for p in N};who=collections.Counter();gave=collections.Counter();nogo=0;died=0
        for i,x in enumerate(L):
            t=tick(i)
            if t<a or t>a+win: continue
            q=re.match(r'(Kindred|Sol|Echo) (.*)',x)
            if not q: continue
            y=q[2]
            z=re.search(r'strikes a sheep, (\d+) of its kind in sight',y)
            if z: sight=max(sight,int(z[1])); who[q[1]]+=1
            z=re.search(r'picked up (\d+) minecraft:(\w+)_wool',y)
            if z: wool[q[1]][z[2]]+=int(z[1])
            if re.search(r'BLOCKED.*\[(Approach|Hunt|Pick up).*(sheep|wool)\]',y): nogo+=1
            if ' died at' in ' '+y: died+=1
        out.append(f"{win//1200} min: most in sight {sight}, wool { {p:dict(c) for p,c in wool.items() if c} }, refused {nogo}, deaths {died}")
    print(b,s,'first',a,'bed',bed,'|',' | '.join(out))
