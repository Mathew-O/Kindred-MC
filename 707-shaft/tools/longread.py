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
sys.path.insert(0,'tools'); import circle
print('\nthrough / where it stands at the end / climb step-ups / circle ticks')
for n in N:
    con=open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace').read()
    g=re.findall(r'\]: Sol goal at (-?\d+ -?\d+ -?\d+): (.*)',con); thru=bool(re.search(r'Sol has made the advancement \[We Need to Go Deeper\]',con))
    print(n,'through' if thru else 'NOT through, at '+g[-1][0]+': '+g[-1][1][:90],'| step ups',sum('Climb to find another way: step up' in x[1] for x in g),'| circle',sum(b-a for a,b,_,_ in circle.rounds(n)))
print(subprocess.run(['python3','tools/starts.py',*N],capture_output=True,text=True).stdout)
