"""heightmap.py <region dir> x0 x1 z0 z1 ytop ybot: for each column the highest non-air cell's height, ~ where it is water. Read only."""
import sys,subprocess,os
D,x0,x1,z0,z1,yt,yb=sys.argv[1],*map(int,sys.argv[2:8]); g={}
here=os.path.dirname(os.path.abspath(__file__))
for l in subprocess.run([sys.executable,'-I',here+'/dumpbox.py',f'{D}/r.{x0>>9}.{z0>>9}.mca',*map(str,(x0,x1,yb,yt,z0,z1))],capture_output=True,text=True).stdout.split('\n'):
    if '=' in l: k,v=l.split('=',1); g[tuple(map(int,k.split(',')))]=v
AIR=('air','cave_air'); PL=('grass','fern','flower','poppy','dandel','dead_b','bush','leaves')
print('columns x=%d..%d'%(x0,x1))
for z in range(z0,z1+1):
    r=[]
    for x in range(x0,x1+1):
        for y in range(yt,yb-1,-1):
            b=g.get((x,y,z),'?').split('[')[0]
            if b not in AIR and not(b.startswith('short') or b in('tall_grass','fern','dead_bush','snow') or 'leaves' in b): r.append(('~' if b=='water' else ' ')+'%02d'%y); break
        else: r.append(' ..')
    print('z%4d'%z,''.join(r))
