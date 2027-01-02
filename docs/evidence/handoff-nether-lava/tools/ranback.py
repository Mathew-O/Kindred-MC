# what ran (tasks completed), not what the plan line says: every finished walk back to the first brick, and how far off it was before
import re,gzip
for f,p in (('e40c10/c303.gz','Kindred'),('e40c10/c303.gz','Sol'),('e40c12/e40c12-6927f5d-202-console.txt.gz','Kindred')):
    F=None;far=0;inn=False;q=None;n=0;out=[];done={}
    for l in gzip.open(f,'rt',errors='replace'):
        m=re.search(p+r' sees a fortress at (-?\d+), (-?\d+), (-?\d+)',l) or re.search(p+r' fortress at (-?\d+), (-?\d+), (-?\d+):',l)
        if m:
            nF=tuple(map(int,m.groups()))
            if nF!=F: F=nF;inn=False;far=0
        if not F: continue
        if p+' died' in l: inn=False;far=0
        m=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l) or re.search(p+r' walk toward .* at (-?\d+), (-?\d+), (-?\d+)()',l)
        if m:
            q=tuple(map(int,m.groups()[:3]));d=sum((a-b)**2 for a,b in zip(q,F))**.5
            if d<=24: inn=True
            if inn: far=max(far,d)
        m=re.search(p+r' native_\w+ (COMPLETED|FAILED|BLOCKED|CANCELLED)[^\[]*\[(.*)\]',l)
        if m and inn:
            k=re.sub(r'north|south|east|west','*',m[2]).split(':')[0]
            done[(k,m[1])]=done.get((k,m[1]),0)+1
            if 'to the fortress' in k and far>24: out.append((l[1:9],round(far,1)));far=0
    print(p,F,'returns after being past 24:',len(out),out);print('  ',sorted(((v,)+k for k,v in done.items() if 'blaze' in k[0] or 'fortress' in k[0]),reverse=True)[:14])
