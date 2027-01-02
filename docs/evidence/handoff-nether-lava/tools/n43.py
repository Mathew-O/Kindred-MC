# F-25c6n43: lava spells and deaths begun within 100 ticks of a stair's or a dig-down's step in the Nether; whether a cell of its last steps was open already
import glob,re
from ep import load
F=[('A',f) for f in glob.glob('za16/*/*/console.txt')]+[('B',f) for f in glob.glob('zb16/*/*/console.txt')]+[('17',f) for f in glob.glob('zc17/*/x/console.txt')]+[('18',f) for f in glob.glob('zc18/*/*/console.txt')]
print('games',len(F)); steps=0; out=[]
for b,f in sorted(F):
    s=f.split('/')[1]; L,tick=load(f); world={}; H={}; lastspell={}
    for i,l in enumerate(L):
        m=re.match(r'(\w+) steps through the portal from (\S+?):',l)
        if m: world[m[1]]='N' if m[2]=='overworld' else 'O'
        m=re.match(r'(\w+) goal at (\S+) (\S+) (\S+): (.*)',l)
        if m and re.search(r': (step down|clear|stairs down|advance|down)|[Dd]ig down|[Ss]tair',m[5]):
            H.setdefault(m[1],[]).append((i,tick(i),(int(m[2]),int(m[3]),int(m[4])),m[5].strip()))
            if world.get(m[1])=='N' and 'step down' in m[5]: steps+=1
        m=re.match(r'(\w+) hazard spell at ([-\d]+), ([-\d]+), ([-\d]+) in (\S+): (.*)',l)
        if m and m[5]=='the_nether' and 'lava' in m[6].split('retreat cells')[0]:
            p=m[1];t=tick(i); h=[x for x in H.get(p,[]) if 0<=t-x[1]<=100]
            down=[x for x in h if re.search('step down|stairs down|[Dd]ig down',x[3])]
            if down and t-lastspell.get(p,-999)>100:
                d=None
                for j in range(i,min(i+4000,len(L))):
                    if tick(j)>t+400: break
                    q=re.match(p+r' died at (.*?): (.*?) \(tick',L[j])
                    if q: d=(tick(j)-t,q[2]); break
                out.append((b,s,p,t,(m[2],m[3],m[4]),m[6][:90],[(x[1]-t,x[2],x[3][-60:]) for x in h][-7:],d))
            lastspell[p]=t
        m=re.match(r'(\w+) died at',l)
        if m: world[m[1]]='O'
print('step-down goals in the Nether',steps,'| lava spells within 100 ticks of one',len(out),'| dead within 400',sum(o[-1] is not None for o in out))
for o in out:
    print('\n##',*o[:5],o[5],'| DEAD' if o[-1] else '| lived',o[-1] or '')
    for x in o[6]: print('    ',*x)
