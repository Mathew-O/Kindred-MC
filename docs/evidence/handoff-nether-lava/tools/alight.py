import re,runpy,io,contextlib
with contextlib.redirect_stdout(io.StringIO()): ns=runpy.run_path('lava12.py')
D=ns['D']
for k,r in enumerate(ns['sel'],1):
    seed,n,t=r[0],r[1],r[2]; L=open(f"{D}e40c12r-6927f5d-{seed}-console.log",errors='replace').read().split('\n')
    i=next(i for i,l in enumerate(L) if re.search(n+r' died at .*\(tick %d'%round(t+r[9][0]),l))
    ci=max(j for j in range(i) if n+' steps through the portal from overworld' in L[j])
    print(f"\n#### {k}. {seed} {n} +{round(r[9][0])} {r[9][1]}")
    o=[]
    for j in range(ci,i+1):
        l=L[j]
        if re.search(r'\b'+n+r'\b.*(alight|hazard spell|lava escape|fight (starts|ends)|badly hurt|fire ticks|not get out|knock|fireball)',l):
            s=re.sub(r'^.*?INFO\]: ','',l); s=re.sub(r'; lava escape:.*','',s)
            o.append(f"  {l[1:9]} {s[:560]}")
    for x in o[-9:]: print(x)
