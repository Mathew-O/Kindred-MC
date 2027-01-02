import re,sys,glob
S='/tmp/claude-0/s/972100221791/scratchpad'; sys.path.insert(0,S+'/py'); from mca import World
PASS={'air','cave_air','fire','soul_fire','crimson_roots','warped_roots','crimson_fungus','warped_fungus','nether_sprouts','brown_mushroom','red_mushroom','torch','wall_torch','?'}
def look(w,x,y,z):
    """What a step from standing in (x,y,z) onto this column meets: wall, ground (within 1 up / 3 down), lava, drop."""
    if w.at(x,y,z) not in PASS and not w.at(x,y,z).startswith('lava'):
        return 'g' if w.at(x,y+1,z) in PASS and w.at(x,y+2,z) in PASS else 'w'
    for d in range(0,5):
        b=w.at(x,y-d,z)
        if b.startswith('lava'): return 'L'
        if b not in PASS: return 'g' if d<=4 and d-1<=3 else 'D'
    return 'D'
def foot(w,p):
    x,y,z=p
    n,s,e,o=(look(w,x,y,z-1),look(w,x,y,z+1),look(w,x+1,y,z),look(w,x-1,y,z))
    bad=lambda a:a in'LD'
    return n+e+s+o,(bad(n) and bad(s)) or (bad(e) and bad(o))
for seed in ('101','303','31102026','404','606','707'):
    f=glob.glob(f'{S}/c13/*-{seed}-console.txt')[0]; L=open(f,errors='replace').read().split('\n'); w=World(f'{S}/v13/{seed}/DIM-1/region')
    dim={}
    for l in open(f'{S}/c13/deaths-by-dimension.txt'): pass
    for i,l in enumerate(L):
        m=re.search(r'INFO\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (\w+), (.*?);',l)
        if not m: continue
        nm=m[1]; p=tuple(map(int,m.group(2,3,4)))
        # Nether if any nether-named goal or the world there has the ground it stood on
        t=lambda s:int(s[1:3])*3600+int(s[4:6])*60+int(s[7:9])
        c=[]; k=i; 
        while k>0 and t(L[i])-t(L[k])<=12:
            q=re.search(rf'\b{nm} (?:goal )?at (-?\d+),? (-?\d+),? (-?\d+)',L[k])
            if q: 
                q=tuple(map(int,q.groups())); 
                if not c or c[-1][1]!=q: c.append((t(L[i])-t(L[k]),q))
            k-=1
        nether=w.at(p[0],p[1]-1,p[2])!='?' and any(re.search('Fortress|Nether|blaze|fortress',x) for x in L[max(0,i-60):i+1] if nm in x)
        if not nether: continue
        print(seed,nm,m[6],m[5][:60],'|',re.search(r'doing "(.*?)"',l)[1][:50] if 'doing' in l else '')
        print('    ',' '.join(f"-{a}s {q[0]},{q[1]},{q[2]} {foot(w,q)[0]}{'*NARROW' if foot(w,q)[1] else ''};" for a,q in reversed(c[:12])))
