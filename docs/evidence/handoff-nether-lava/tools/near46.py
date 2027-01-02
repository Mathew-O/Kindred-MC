import ground,sys,math
ground.G='/tmp/claude-0/s/972100221791/scratchpad/gen/toes/'
from ground import *
def show(seed,cx,cy,cz,r=5,ys=range(3,-6,-1)):
    w=World(seed); names={}
    for dy in ys:
        print('y',cy+dy,' x',cx-r,'..',cx+r)
        for z in range(cz-r,cz+r+1):
            row=''
            for x in range(cx-r,cx+r+1):
                b=str(w.get(x,cy+dy,z)); n=b.split(':')[-1]
                k={'air':'.','lava':'~','netherrack':'#','nether_bricks':'B','cave_air':'.','basalt':'b','blackstone':'k','soul_sand':'s','gravel':'g','crimson_nylium':'n','nether_brick_fence':'f','soul_soil':'S','magma_block':'m','None':'?'}.get(n,'*')
                if k=='*': names[n]=1
                row+=k
            print('  z',z,row)
    print(names)
a=sys.argv; show(a[1],int(a[2]),int(a[3]),int(a[4]))
