import re,glob
from ep import load
D='''c18 404 Sol 132292;c18 303 Sol 182097;c18 505 Kindred 77258;c18 505 Kindred 118958;c19 202 Kindred 275652;c19 303 Kindred 234921;c19 606 Echo 135255;c20 202 Sol 122896;c20 303 Kindred 186597;c20 31102026 Kindred 180567;c20 505 Sol 135271;c20 8675309 Echo 160949;c20 8675309 Echo 262213;c20 606 Echo 116203'''
C={}
for a in D.split(';'):
    b,s,p,t=a.split();t=int(t)
    if (b,s) not in C: C[b,s]=load(glob.glob(f'z{b}/{s}/*/console.txt')[0])
    L,tick=C[b,s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t}' in l)
    f=[];h=[]
    for i in range(e,0,-1):
        T=tick(i)-t
        if T<-1500: break
        l=L[i]
        m=re.match(p+r' fight starts with (\w+): health ([\d.]+), food (\d+).*?mobs within 8 (\{.*?\}|none)',l)
        if m: f.append((T,m[1],m[2],'food '+m[3],m[4]))
        m=re.match(p+r' hurt fast: (.*?); health ([\d.]+)',l)
        if m: h.append((T,re.sub(r' in \d+ ticks, \d+ hit\(s\),','',m[1])[:60],m[2]))
    print(b,s,p,t,L[e].split(': ',1)[1][:58]); print('   fights',f[:4]); print('   hurt',h[:4])
