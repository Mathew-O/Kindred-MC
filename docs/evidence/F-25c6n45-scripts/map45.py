from ground import *
import re,json
CASES={
'31102026K':('zc19','31102026','Kindred',130755,(141,58,-188)),
'202K':('zc19','202','Kindred',82533,(268,69,-301)),
'707S':('zc19','707','Sol',227450,(80,61,44)),
'101S':('zc19','101','Sol',254193,(-248,45,-52)),
'505K':('zc19','505','Kindred',124613,(203,43,13)),
'606S':('zc19','606','Sol',76368,(-106,54,239)),
'303E':('zc19','303','Echo',194859,(11,66,-20)),
'303K18':('zc18','303','Kindred',153988,(-8,59,14)),
'303S18':('zc18','303','Sol',136831,(-13,89,-33)),
'505E18':('zc18','505','Echo',153022,(-390,51,145)),
'202E18':('zc18','202','Echo',128677,(-20,60,46))}
def world(k):
    b,s,p,t,at=CASES[k]; w=World(s); d=f'{b}/{s}/{s}/replays/world/{p}-{t}/'
    o=json.load(open(d+'replay.json'))['origin']; txt=open(d+'replay.snbt').read(); sz=[33,17,33]
    for x in range(33):
        for y in range(17):
            for z in range(33): w.over[o[0]+x,o[1]+y,o[2]+z]='air'
    for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',txt): w.over[tuple(int(m[i+1])+o[i] for i in range(3))]=m[4]
    return w,at
def stand(w,x,y,z): return solid(w.get(x,y-1,z)) and is_open(w.get(x,y,z)) and is_open(w.get(x,y+1,z))
def drop(w,x,y,z,deep=4):
    """a column beside a stander at y: 'L' open to lava, 'D' open 4 or more down, None floor or wall"""
    if not is_open(w.get(x,y,z)) and w.get(x,y,z)!='lava' or (w.get(x,y+1,z) is not None and solid(w.get(x,y+1,z))): return None
    q=y
    while q>-1 and is_open(w.get(x,q,z)): q-=1
    if w.get(x,q,z)=='lava': return 'L'
    return 'D' if y-1-q>=deep else None
if __name__=='__main__':
    for k in sys.argv[1:]:
        w,(ax,ay,az)=world(k); print('==',k,(ax,ay,az),'floor under:',w.get(ax,ay-1,az)); R=14
        for z in range(az-R,az+R+1):
            row=''
            for x in range(ax-R-4,ax+R+5):
                c='?'
                if (x,z)==(ax,az): c='@'
                else:
                    for dy in (0,1,-1,2,-2,3,-3):
                        if stand(w,x,ay+dy,z): c={0:'.',1:'1',-1:'a',2:'2',-2:'b',3:'3',-3:'c'}[dy]; break
                    else:
                        d=drop(w,x,ay,z); c={'L':'~','D':'v',None:'#'}[d]
                row+=c
            print(row,z)
