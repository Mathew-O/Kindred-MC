# where the player of a replay could walk, step up one, or drop (up to N), by its recorded blocks alone; the replay's box only
import json,re,collections,sys
b=sys.argv[1]; drop=int(sys.argv[2])
d=json.load(open(b+'/replay.json')); t=open(b+'/replay.snbt').read()
B={tuple(map(int,m[1].split(','))):m[2] for m in re.finditer(r'pos: \[([-\d, ]+)\][^}]*?state: "minecraft:([^"]*)"',t)}
O=d['origin'];S=d['size']; soft=re.compile(r'^(air|cave_air|fire|soul_fire|torch|wall_torch|crimson_roots|warped_roots|crimson_fungus|warped_fungus|nether_sprouts|.*_vines|snow)')
sol=lambda p: p in B and not soft.match(B[p]) and not B[p].startswith(('lava','water'))
free=lambda p: not sol(p) and not B.get(p,'').startswith(('lava','fire'))
if __name__=='__main__':
    st=tuple(int(v) for v in d['at']); print('origin',O,'size',S,'at',st,'world',[a+o for a,o in zip(st,O)],collections.Counter(v.split('[')[0] for v in B.values()).most_common(8))
    seen={st};q=[st]
    while q:
        x,y,z=q.pop()
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            n=None
            X,Z=x+dx,z+dz
            if not(0<=X<S[0] and 0<=Z<S[2]): seen.add('EDGE'); continue
            if free((X,y,Z)) and free((X,y+1,Z)):
                for k in range(0,drop+1):
                    if sol((X,y-k-1,Z)): n=(X,y-k,Z);break
                    if B.get((X,y-k-1,Z),'').startswith('lava'): break
            elif sol((X,y,Z)) and free((X,y+1,Z)) and free((X,y+2,Z)) and free((x,y+2,z)): n=(X,y+1,Z)
            if n and n not in seen and n[1]>=0: seen.add(n);q.append(n)
    P=[s for s in seen if s!='EDGE']; print('drop',drop,'cells',len(P),'edge','EDGE' in seen,'y',min(p[1] for p in P)+O[1],max(p[1] for p in P)+O[1]); print(sorted(tuple(a+o for a,o in zip(p,O)) for p in P)[:40])
