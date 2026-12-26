import warnings;warnings.filterwarnings('ignore')
from all import *
sys.path.insert(0,'../rf/tools/corpus'); import roofs
N=[('20261030','Echo',266679),('303','Echo',162759),('31102026','Sol',174882),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',274944),('707','Sol',29323),('8675309','Sol',196182)]
print('=S')
def terr(r):
    d=f"../gc/a/c74/{r['s']}/{r['s']}/replays/world/{r['p']}-{r['T']}"; t=open(d+'/replay.snbt').read(); o=r['rj']['origin']; b={}
    for x,y,z,s in roofs.CELL.findall(t): b[int(x)+o[0],int(y)+o[1],int(z)+o[2]]=s
    return b,o,r['rj']['size']
for r in R:
    if (r['s'],r['p'],r['T']) not in N: continue
    b,o,sz=terr(r); inside=lambda c:all(o[k]<=c[k]<o[k]+sz[k] for k in range(3))
    solid=lambda c:(c in b) and not roofs.OPEN.fullmatch(b[c])
    def op(p):
        x,y,z=p; cs=[(x+dx,yy,z+dz) for dx,dz in((1,0),(-1,0),(0,1),(0,-1)) for yy in(y,y+1)]+[(x,y+2,z)]
        return sum(not solid(c) for c in cs) if all(map(inside,cs)) else None
    path=[]
    for t,l in r['sp']:
        m=re.match(r['p']+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m and t>=-1500: path.append((t,(int(m[1]),int(m[2]),int(m[3])),m[4]))
    th=next((x for x in path if x[0]>=r['start'] and re.search('fight back|outmatched',x[2])),None)
    seen=[(t,re.search(r'sees a (\w+), ([\d.]+) off, (not after it|after it)',l)) for t,l in r['sp']]; seen=[(t,m[1],m[2],m[3]) for t,m in seen if m and t>=r['start']-200]
    at=[(t,p,op(p)) for t,p,_ in path if th and th[0]-200<=t<=th[0]]
    aft=[(t,p,op(p)) for t,p,_ in path if th and t>=th[0]]
    own=[g for t,p,g in path if th and th[0]-400<=t<th[0] and re.search('clear|step up',g)]
    print(r['s'],r['p'],r['T'],'threat at',th and th[:2],'openings',op(th[1]) if th else None,'| before',[(t,n) for t,_,n in at][-5:],'| after',[(t,n) for t,_,n in aft],'| seen',seen[-3:],'| own cut steps',len(own),'pick',any('pickaxe' in e['stack']['id'] for e in r['inv']))
