import glob,re,collections
from ep import load
F=sorted(glob.glob('za16/*/*/console.txt')+glob.glob('zb16/*/*/console.txt')+glob.glob('zc17/*/x/console.txt')+glob.glob('zc18/*/*/console.txt'))
C=collections.Counter(); out=[]; K=collections.Counter()
for f in F:
    L,tick=load(f); br={}; last={}; dim={}
    for i,l in enumerate(L):
        m=re.match(r'(\w+) steps through the portal from (\S+?):',l)
        if m: dim[m[1]]='N' if m[2]=='overworld' else 'O'
        m=re.match(r'(\w+) native_break COMPLETED \[(.*)\]',l)
        if m:
            br.setdefault(m[1],[]).append((tick(i),m[2]))
            if dim.get(m[1])=='N':
                C['blocks dug in the Nether, by the portal lines']+=1
                if 'Dig down' in m[2] : C['of them by a dig down']+=1
        m=re.match(r'(\w+) goal at .*?(Dig down[^:]*|[Cc]ut through[^:]*): step down',l)
        if m and dim.get(m[1])=='N': C['steps down: '+re.sub(r' (north|south|east|west).*| toward.*','',m[2])]+=1
        m=re.match(r'(\w+) hazard spell at ([-\d]+), ([-\d]+), ([-\d]+) in the_nether: (.*)',l)
        if m:
            p=m[1]; t=tick(i); head=m[5].split('retreat cells')[0]
            if 'lava' in head and t-last.get(p,-999)>100:
                C['lava spells']+=1; h=[x for x in br.get(p,[]) if 0<=t-x[0]<=100]
                if h:
                    d=None
                    for j in range(i,min(i+4000,len(L))):
                        if tick(j)>t+400: break
                        q=re.match(p+r' died at (.*?): \w+ (.*?) \(tick',L[j])
                        if q: d=q[2]; break
                    out.append((f.split('/')[0]+'/'+f.split('/')[1],p,t,(m[2],m[3],m[4]),head[16:120],h[-1][0]-t,h[-1][1][-70:],d))
            if 'lava' in head: last[p]=t
        m=re.match(r'(\w+) died at',l)
        if m: dim[m[1]]='O'
for k,v in C.items(): print(v,k)
print('lava spells with a block dug within 100 ticks before',len(out),'dead within 400',sum(o[-1] is not None for o in out))
for o in out: print(*o,sep=' | ')
