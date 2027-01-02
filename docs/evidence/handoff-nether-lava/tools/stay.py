import re,glob,statistics as st
from math import comb
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
def rd(t):
    D={}
    for n in range(1,21):
        try: tx=open(f'{S}{t}{n}.log',errors='replace').read()
        except OSError: continue
        for m in re.finditer(r'Stay-covered fixture: (\w+): died (\w+) at (-?\d+); health ([\d.]+); arrows (\d+), blows (\d+); bread eaten (-?\d+); the skeleton (\w+), saw it (\d+) ticks; kept behind cover (\d+)',tx):
            D.setdefault(m[1],[]).append((m[2]=='true',float(m[4]),int(m[5]),int(m[6]),int(m[9]),int(m[10]),int(m[3])))
    return D
def fisher(a,n,b,m): # P(change deaths<=a)
    k=a+b; return sum(comb(n,i)*comb(m,k-i) for i in range(0,a+1) if 0<=k-i<=m)/comb(n+m,k)
M,C=rd('scma'),rd('scsa')
for c in ('Stayone','Staytwo'):
    m,s=M.get(c,[]),C.get(c,[]); 
    for nm,x in(('main',m),('stays',s)):
        if x: print(c,nm,'n',len(x),'died',sum(r[0] for r in x),'median health',st.median(r[1] for r in x),'mean %.1f'%st.mean(r[1] for r in x),'arrows/play %.2f'%st.mean(r[2] for r in x),'blows %.2f'%st.mean(r[3] for r in x),'seen med',st.median(r[4] for r in x),'kept med',st.median(r[5] for r in x),sorted(r[1] for r in x))
    if m and s: print('  Fisher fewer deaths p=%.3f'%fisher(sum(r[0] for r in s),len(s),sum(r[0] for r in m),len(m)))
