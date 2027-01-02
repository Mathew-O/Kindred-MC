import json,re,math,glob
from ep import load
soft=re.compile(r'^(air|cave_air|fire|soul_fire|torch|wall_torch|crimson_roots|warped_roots|crimson_fungus|warped_fungus|nether_sprouts|.*_vines|snow|nether_portal)')
D=json.load(open('z28.json')); C={}
for a,s,p,t,w,g in D:
    k=(a,s)
    if k not in C: C[k]=load(glob.glob(f'{a}/{s}/*/console.txt')[0])
    L,tick=C[k]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l); lo=e
    while lo>0 and tick(lo)>t-300: lo-=1
    W=[(tick(i)-t,L[i]) for i in range(lo,e+1) if L[i].startswith(p)]
    f=next(((T,tuple(map(int,re.search(r'hazard spell at (-?\d+), (-?\d+), (-?\d+)',l).groups()))) for T,l in W if 'hazard spell at' in l and re.search('saw (in )?lava',l)),None)
    esc=next((T for T,l in W if re.search('lava escape: |native_lava_escape',l)),None); none=any('no dry ground in sight' in l for T,l in W)
    ys=[(T,int(m[1])) for T,l in W for m in [re.search(r' goal at -?\d+ (-?\d+) ',l)] if m and (not f or T<f[0])]
    top=max([y for T,y in ys if T>(f[0] if f else 0)-120] or [0])
    bank='?'
    if g:
        d=json.load(open(g)); txt=open(g.replace('.json','.snbt')).read(); O=d['origin']; Z=d['size']
        B={tuple(map(int,m[1].split(','))):m[2] for m in re.finditer(r'pos: \[([-\d, ]+)\][^}]*?state: "minecraft:([^"]*)"',txt)}
        sol=lambda q:q in B and not soft.match(B[q]) and not B[q].startswith(('lava','water'))
        clear=lambda q:not B.get(q,'').startswith('lava') and not sol(q)
        x,y,z=[v-o for v,o in zip(f[1] if f else d['at'],O)]; x,y,z=int(x),int(y),int(z)
        # surface of the lava in this column
        yy=y
        while B.get((x,yy+1,z),'').startswith('lava'): yy+=1
        best=None
        for X in range(Z[0]):
          for Zz in range(Z[2]):
            for Y in range(yy-1,yy+3):
              if 0<Y<Z[1]-1 and sol((X,Y-1,Zz)) and clear((X,Y,Zz)) and clear((X,Y+1,Zz)):
                r=math.hypot(X-x,Zz-z)
                if best is None or r<best[0]: best=(round(r,1),Y-yy)
        bank=best
    print(a[1:4],s,p,t,w[8:],'| first lava',f,'| height before',top-(f[1][1] if f else 0),'| escape at',esc,'none in sight' if none else '','| bank',bank)
