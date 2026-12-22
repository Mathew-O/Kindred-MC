import re,sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
NEAR=re.compile(r'goal at -?[0-9]+ -?[0-9]+ -?[0-9]+: End: Blaze rods: Look for blazes about the fortress - ((Explore|Make a way|Cut through) (north|south|east|west) for blazes|Walk along the fortress for blazes|Make a way onto the fortress|(Walk to|Wait by) the blaze spawner)')
SEES=re.compile(r'\]: \w+ sees a fortress at ')
def f(p):
    n=s=None; c=0
    for l in open(p,errors='replace'):
        if NEAR.search(l): c+=1; n=n or l.strip()[:150]
        if s is None and SEES.search(l): s=l.strip()[:110]
    return str(Path(p).parent.parent.name)+' '+Path(p).parent.name,c,n,s
S=Path('/tmp/claude-0/s/794323434086/scratchpad')
ps=[str(p) for b in ('e40c10/run/e40c10-5de0ed6','e40c11/run/e40c11-97a9e8f','e40c12/run/e40c12-6927f5d') for p in sorted((S/b).glob('*/console.txt'))]
tot=0
with ProcessPoolExecutor(2) as ex:
    for name,c,n,s in ex.map(f,ps):
        tot+=c
        if n or s: print(name,'| near',c,n,'| first sight',s)
print('consoles',len(ps),'near matches',tot)
