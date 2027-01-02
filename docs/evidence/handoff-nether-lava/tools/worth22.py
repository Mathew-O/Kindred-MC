import re,glob,math,sys,os
sys.path.insert(0,'/tmp/claude-0/s/972100221791/scratchpad/f4')
from ground import load
R='/tmp/claude-0/s/972100221791/scratchpad/'
def lava(world,who,to):
    best=None
    for d in glob.glob(world+'/%s-*'%who):
        try: j,c=load(d)
        except Exception: continue
        o=j['origin']; rel=tuple(to[i]-o[i] for i in range(3))
        if not str(c.get(rel,'')).startswith('nether_portal'): continue
        cells=[rel]+[(rel[0]+dx,rel[1],rel[2]+dz) for dx,dz in((1,0),(-1,0),(0,1),(0,-1)) if str(c.get((rel[0]+dx,rel[1],rel[2]+dz),'')).startswith('nether_portal')]
        n=sum(any(str(c.get((x+dx,y+h,z+dz),'')).startswith('lava') for dx,dz in((1,0),(-1,0),(0,1),(0,-1)) for h in(0,1)) for x,y,z in cells)
        r='%d of %d cells with lava beside (%s)'%(n,len(cells),os.path.basename(d))
        if best is None or n: best=r
    return best or 'no recording of it'
for run in ('c14','e40'):
    tot=0
    for f in sorted(glob.glob(R+run+'/*/*/console.txt')):
        seed=f.split('/')[-2]; pos={}; sp=[]; cur={}; t=0
        for l in open(f,errors='replace'):
            m=re.search(r'\bat tick (\d+)',l)
            if m: t=max(t,int(m[1]))
            m=re.search(r'INFO\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): ',l)
            if m: pos[m[1]]=tuple(map(int,m.group(2,3,4)))
            m=re.search(r'INFO\]: (\w+) makes a way into the portal: at (-?\d+), (-?\d+), (-?\d+)',l)
            if m: pos[m[1]]=tuple(map(int,m.group(2,3,4)))
            m=re.search(r'INFO\]: (\w+) native_goto BLOCKED: .*toward (-?\d+), (-?\d+), (-?\d+) \[(Walk into the portal|Back through the portal for food)\]',l)
            if m and m[1] in pos:
                w=m[1]; to=tuple(map(int,m.group(2,3,4)))
                if math.dist(pos[w],to)<=3.5:
                    c=cur.get((w,to))
                    if c and t-c[1]<=6000: c[1]=t; c[2]+=1
                    else: c=[t,t,1,pos[w],m[5]]; cur[(w,to)]=c; sp.append((w,to,c))
        for w,to,c in sp:
            tot+=c[1]-c[0]; print(run,seed,w,to,'from',c[3],'ticks %d..%d %.1f min'%(c[0],c[1],(c[1]-c[0])/1200),c[2],'refused,',c[4],'|',lava(os.path.dirname(f)+'/replays/world',w,to))
    print(run,'minutes %.1f'%(tot/1200))
