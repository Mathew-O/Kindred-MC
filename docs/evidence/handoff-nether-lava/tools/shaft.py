import sys; S='/tmp/claude-0/s/972100221791/scratchpad'; sys.path.insert(0,S+'/py'); from mca import *
def show(seed,x,z,y0,y1,r=4):
    w=World(f'{S}/v14/{seed}/z/{seed}/DIM-1/region'); print(f'\n### {seed} shaft at {x},{z}; section levels {y1}..{y0}')
    for y in range(y1,y0-1,-1):
        print(f'{y:3} W-E(z={z}) '+''.join(ch(w.at(xx,y,z)) for xx in range(x-r,x+r+1))+'   N-S(x='+str(x)+') '+''.join(ch(w.at(x,y,zz)) for zz in range(z-r,z+r+1)))
    print('drop from feet level y1-ish: depth to first solid/lava under each cell, feet at',y1-3)
    f=y1-3
    for zz in range(z-r,z+r+1):
        o=''
        for xx in range(x-r,x+r+1):
            b=w.at(xx,f,zz)
            if b not in('air','cave_air','fire','?') and not b.startswith('lava'): o+='  ##'; continue
            d=0
            while d<24 and w.at(xx,f-1-d,zz) in('air','cave_air','fire'): d+=1
            b=w.at(xx,f-1-d,zz); o+=f' {d:2}'+('L' if b.startswith('lava') else 'M' if 'magma' in b else '.')
        print(f'{zz:5}',o,' <' if zz==z else '')
show('101',-165,-98,64,80); show('101',-155,-94,61,79); show('606',-3,-38,66,82); show('8675309',-266,274,33,44)
