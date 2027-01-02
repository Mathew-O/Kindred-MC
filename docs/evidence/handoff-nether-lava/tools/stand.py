import sys; S='/tmp/claude-0/s/972100221791/scratchpad'; sys.path.insert(0,S+'/py'); from mca import *
seed,x0,x1,z0,z1,y0,y1=sys.argv[1],*map(int,sys.argv[2:8])
w=World(f'{S}/v14/{seed}/z/{seed}/DIM-1/region')
A=('air','cave_air','fire','?')
print('stands (feet y) per column, within',y0,y1); print('      '+''.join(f'{x:9}' for x in range(x0,x1+1)))
for z in range(z0,z1+1):
    o=''
    for x in range(x0,x1+1):
        s=[]
        for y in range(y1,y0-1,-1):
            a,b,c=w.at(x,y,z),w.at(x,y+1,z),w.at(x,y-1,z)
            if a in A and c not in A: s.append(f'{y}{"L" if c.startswith("lava") else "M" if "magma" in c else ""}{"" if b in A else "-"}')
        o+=f'{"/".join(s[:2]) or "#":>9}'
    print(f'{z:5} {o}')
