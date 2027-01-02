import re,glob,csv,io,subprocess
from ep import load
rows=list(csv.DictReader(io.StringIO(subprocess.run(['git','-C','/home/user/pn46','show','origin/main:docs/evidence/eval/nether-beginnings/beginnings.csv'],capture_output=True,text=True).stdout)))
D=[(r['batch'][-3:],r['seed'],r['player'],int(r['tick']),r['began']) for r in rows]
E='''101 Echo 239235;202 Sol 122896;202 Sol 183251;202 Kindred 194076;202 Echo 215984;20261030 Echo 210289;20261030 Kindred 215789;20261030 Sol 227959;303 Sol 127017;303 Kindred 129547;303 Echo 160859;303 Kindred 186597;303 Sol 280562;31102026 Kindred 180567;404 Sol 63442;404 Kindred 205023;404 Sol 275452;505 Sol 79727;505 Kindred 110887;505 Sol 135271;505 Kindred 185342;505 Sol 205424;505 Echo 257029;606 Echo 116203;606 Sol 131766;606 Kindred 174874;707 Echo 54491;707 Kindred 124324;707 Sol 163698;707 Kindred 221628;707 Sol 271783;8675309 Echo 60604;8675309 Echo 118688;8675309 Sol 142605;8675309 Echo 160949;8675309 Echo 262213'''
D+=[('c20',)+(a.split()[0],a.split()[1],int(a.split()[2]),'') for a in E.split(';')]
C={}
for b,s,p,t,g in D:
    k=(b,s)
    if k not in C: C[k]=load(glob.glob(f'z{b}/{s}/*/console.txt')[0])
    L,tick=C[k]
    e=next((i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t}' in l),None)
    if e is None: print('??',b,s,p,t); continue
    lo=e
    while lo>0 and tick(lo)>t-600: lo-=1
    ev=[]
    for i in range(lo,e+1):
        l=L[i]
        m=re.search(r'\b'+p+r' treed spell (at|over|given up|still on)?',l)
        if m or (re.search(r'\b'+p+r'\b.*treed spell',l)):
            after=re.search(r'after (\d+) ticks',l); at=re.search(r'at (-?\d+, \d+, -?\d+)',l)
            ev.append((tick(i)-t,re.search(r'treed spell (over|given up|at|still)?',l)[1] or '',at and at[1],after and after[1]))
    if ev: print(b,s,p,t,g,'|',ev[:1],'...',ev[-3:])
