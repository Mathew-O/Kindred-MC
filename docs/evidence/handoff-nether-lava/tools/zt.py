import re,glob
S='/tmp/claude-0/s/972100221791/scratchpad/runs/'
for t in('zta','ztb'):
    lava=0;rows=[]
    for n in range(1,21):
        try: L=open(f'{S}{t}{n}.log',errors='replace').read()
        except OSError: continue
        m=re.search(r'Toss length \(Zedtoss\): in lava (\w+).*?; (\d+) ticks, (\d+) blows taken.*?nearest (-?[\d.]+)',L)
        if not m: continue
        T=[(int(a),float(b),float(c),float(d)) for a,b,c,d in re.findall(r'Toss \(Zedtoss\) \d+: tick (\d+), struck [\w ]+? (-?[\d.]+) from the lava, carried ([\d.]+), down (-?[\d.]+)',L)]
        C=len(re.findall(r'Zedtoss native_attack CANCELLED: Hazard',L)); 
        # longest row of blows within 30 ticks of each other
        r=b=1
        for x,y in zip(T,T[1:]):
            r=r+1 if y[0]-x[0]<=30 else 1; b=max(b,r)
        al=len(re.findall(r'Zedtoss (?:alight|hazard spell at)',L))
        rows.append((m[1],int(m[2]),int(m[3]),float(m[4]),'cancels',C,'row',b,'first blow',T[0][0] if T else None)); lava+=m[1]=='true'
    print(t,len(rows),'in lava',lava); [print('  ',*r) for r in rows]
