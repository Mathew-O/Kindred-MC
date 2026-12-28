# where the rule would first act: is there within a few steps a place to dig a hole one wide and two deep: three solid cells down, no lava or open side by the two dug
import re,sys
src=open('way2.py').read(); src=src[:src.index("    L0=min(dc(start),8)-1.5")]+"""
    D={start:0}; q=[start]
    for c in q:
        if D[c]>=6: continue
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            for dy in(0,1,-1,-2):
                n=(c[0]+dx,c[1]+dy,c[2]+dz)
                if n in D: break
                if stand(n) and (cube is None or dc(n)>=3): D[n]=D[c]+1; q.append(n); break
    def hole(c):
        x,y,z=c
        return all(so((x,y-k,z)) and get((x,y-k,z))!='gravel' for k in(1,2,3)) and get((x,y-3,z))!='magma_block' and all(so((x+a,y-k,z+b)) for k in(1,2) for a,b in((1,0),(-1,0),(0,1),(0,-1)))
    H=sorted((D[c],c) for c in D if hole(c)); print('   HOLE',b,s,p,T,'cells in 6 steps',len(D),'to dig in',len(H),H[:1], {get((H[0][1][0],H[0][1][1]-k,H[0][1][2])) for k in(1,2)} if H else '')
"""
exec(src)
