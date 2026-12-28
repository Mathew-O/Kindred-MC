# Nether deaths of thirty games with a wait on a perch out of a hoglin's reach ("treed spell") in the last 600 ticks.
# Run beside ep.py and beginnings.csv, with each run's consoles as z<c18|c19|c20>/<seed>/<seed>/console.txt
import re,glob,csv
from ep import load
D=[(r['batch'][-3:],r['seed'],r['player'],int(r['tick']),r['began']) for r in csv.DictReader(open('beginnings.csv'))]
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
