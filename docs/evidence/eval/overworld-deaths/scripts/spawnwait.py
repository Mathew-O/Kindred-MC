import re,sys
sys.path.insert(0,sys.argv[1]); from tl import load
D=sys.argv[1]
# every wake at night: what it did until the first hostile, a pit, a dig, or day
for d in 'te':
    for s in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        L,tick=load(D,d,s)
        for p in ('Kindred','Sol','Echo'):
            for i,l in enumerate(L):
                m=re.match(p+r' respawned at (-?\d+), (-?\d+), (-?\d+)',l)
                if not m: continue
                t=tick(i); tod=t%24000
                if not 12600<=tod<=22500: continue
                w=0;dig=None;pit=None;host=None;end=None;sh=None;died=None;first=None;ref=None
                prevdug=any('by where it dug in tonight' in x and x.startswith(p) for x in L[max(0,i-400):i])
                for j in range(i,len(L)):
                    x=L[j]
                    if p not in x[:40]: continue
                    u=tick(j)-t
                    if u>11000: break
                    if 'died at' in x and x.startswith(p): died=u;break
                    if (t+u)%24000<12000: end=u;break
                    if 'Wait for daylight]' in x and 'COMPLETED' in x: w+=1
                    if 'goal at' in x and first is None: first=x.split(': ',2)[-1][:46]
                    if 'Dig in for the night' in x and dig is None: dig=u
                    if 'holes up in its own column' in x and pit is None: pit=u
                    if 'A hostile mob is attacking' in x and host is None: host=u
                    if 'night shelter: depth' in x and sh is None: sh=re.sub(r' at -?\d+.*?;',';',x.split('night shelter: ')[1])[:60]
                print(d,s,p,t,'tod',tod,'waits',w,'dig',dig,'pit',pit,'hostile',host,'died',died,'|',sh,'|',first)
