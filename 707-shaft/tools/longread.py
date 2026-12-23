"""longread.py: every finished longR run: after.py's line, corridor ticks, and STRONGHOLD's turn-back line with its place."""
import re,subprocess,sys
from pathlib import Path
exec(compile(open('tools/corridor.py').read().split("G={")[0],'c','exec'))
N=[f'longR{i}' for i in range(1,21) if (Path('tw/out')/f'longR{i}-stage/707-r1/run.json').exists()]
print(subprocess.run(['python3','tools/after.py',*N],capture_output=True,text=True).stdout)
for n in N:
    turns=[]
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        m=re.search(r'F-25c4eo: (\w+) at (-?\d+), (-?\d+), (-?\d+)[^\n]*turns back[^\n]*',l)
        if m:
            x,y,z=map(int,m.groups()[1:]); turns.append((m[1],(x,y,z),'CORRIDOR' if -14<=x<=-10 and 54<=y<=61 and 54<=z<=66 else 'shaft' if x==-14 and z==63 and y>=62 else 'elsewhere'))
    print(n,'corridor ticks',read(n)['ticks'],'| turn-backs',turns or 'none')
