"""slice.py <region dir> x0 x1 y0 y1 z: one east-west slice of a kept world, top row first. Read only."""
import sys,subprocess,os
D,x0,x1,y0,y1,z=sys.argv[1],*map(int,sys.argv[2:7]); g={}
here=os.path.dirname(os.path.abspath(__file__))
for l in subprocess.run([sys.executable,'-I',here+'/dumpbox.py',f'{D}/r.{x0>>9}.{z>>9}.mca',str(x0),str(x1),str(y0),str(y1),str(z),str(z)],capture_output=True,text=True).stdout.split('\n'):
    if '=' in l: k,v=l.split('=',1); g[tuple(map(int,k.split(',')))]=v
def s(b):
    n=b.split('[')[0]
    if n in('air','cave_air'): return '.'
    if n=='water': lv=b.split('level=')[1][:-1]; return 'W' if lv=='0' else 'w'+lv
    return n[:5]
print(f'z={z}; W still water, wN flowing; columns x={x0}..{x1}')
for y in range(y1,y0-1,-1): print('%4d '%y,' '.join('%-5s'%s(g.get((x,y,z),'?')) for x in range(x0,x1+1)))
