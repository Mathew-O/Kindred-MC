# For every Nether death of thirty games: was it "low and can't heal" (F-25c6i17c) at the end or in its last 600 ticks, since when, with what health and food, and its goals then
import re,glob,collections
exec(open('perch.py').read().split("C={}")[0])
C={}
for b,s,p,t,g in D:
    k=(b,s)
    if k not in C: C[k]=load(glob.glob(f'z{b}/{s}/*/console.txt')[0])
    L,tick=C[k]
    e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t}' in l)
    # the spell's start line and its end line
    st=en=None
    for i in range(e+12,max(0,e-60000),-1):
        if i>=len(L): continue
        l=L[i]
        if 'F-25c6i17c: '+p+' ' in l:
            if en is None and 'no longer so' in l:
                if tick(i)<t-700: break
                en=l; continue
            if 'low and can' in l or "can't heal" in l:
                st=(tick(i)-t,l); break
    if en or (st and st[0]>-30000 and not en):
        pass
    if en is None: continue
    m=re.search(r'no longer so: (.*?), health ([\d.]+), food (-?\d+)',en)
    q=re.search(r'health ([\d.]+), food (\d+), to eat (\d+), portal (\d+)',st[1]) if st else None
    low=e
    while low>0 and tick(low)>t-600: low-=1
    goals=collections.Counter()
    for i in range(low,e):
        mm=re.match(p+r' goal at \S+ \S+ \S+: (.*)',L[i])
        if mm: goals[re.sub(r' \(tried.*','',mm[1].split(' - ')[-1])[:38]]+=1
    print(b,s,p,t,g or '-','|',m and m[1],'| began',q and f'hp {q[1]} food {q[2]} eat {q[3]} portal {q[4]}',st and st[0],'|',L[e].split(': ',1)[1][:42],'|',goals.most_common(4))
