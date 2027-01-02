import re,runpy,io,contextlib,sys
with contextlib.redirect_stdout(io.StringIO()): ns=runpy.run_path('cross.py')
D=ns['D']; k=0
import os
N=int(os.environ.get('N','26'))
sel=[r for r in ns['use'] if ns['dead'](r) and re.search('lava|flame|burn',r[9][1])]
print(len(sel))
want=[int(x) for x in sys.argv[1:]]
for r in sel:
    k+=1
    if want and k not in want: continue
    seed,n,t=r[0],r[1],r[2]; L=open(f"{D}e40c12r-6927f5d-{seed}-console.log",errors='replace').read().split('\n')
    dt=t+r[9][0]
    i=next(i for i,l in enumerate(L) if re.search(n+r' died at .*\(tick %d'%round(dt),l))
    ci=max(j for j in range(i) if n+' steps through the portal from overworld' in L[j])
    print(f"\n##### {k}. {seed} {n}: crossed {t}, died +{round(r[9][0])}"); print('  X',L[ci][33:150])
    mine=[l for l in L[ci:i+1] if re.search(r'\b'+n+r'\b',l) and not re.search('asked again|record written|memory (kept|forgotten)|food floor|picked up|cost:|F-25c6i:|lava checks',l)]
    arr=[l for l in mine if 'goal at' in l]
    p=next((re.search(r'goal at (-?\d+) (-?\d+) (-?\d+)',l) for l in arr if 'End: Nether' not in l),None)
    print('  first goal over there:',p.group(0) if p else None)
    NO=globals().get('NOISE'); 
    mine=[l for l in mine if not re.search(r'planned a way|native_wait CANCELLED|digs \(diagnostic|native_goto CANCELLED: Hazard|death replay|j2:',l)]
    for l in mine[-N:]: print('   ',l[1:9],re.sub(r'^.*?INFO\]: ','',l)[:330])
