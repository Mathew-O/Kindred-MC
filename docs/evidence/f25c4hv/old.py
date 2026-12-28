"""The minutes on old ground (ground.py), one row each, with the player's place and the chunks it had stood in for 12,000 ticks."""
import sys,re,os,collections,pickle
from win import L
from ground import minutes,G
if __name__=='__main__':
    O=[]
    for b in('c17','c18'):
        for s in sorted(os.listdir(os.environ.get('GAMES','games')+'/'+b)):
            if s=='z': continue
            M=[m for m in minutes(b,s) if m[4]==0]
            if not M: continue
            ev,r=L(b,s)
            for p in {m[2] for m in M}:
                g=[(t,int(m[2]),int(m[3]),int(m[4]),m[5]) for t,x in ev for m in [G.match(x)] if m and m[1]==p]
                for m in M:
                    if m[2]!=p: continue
                    a=m[3]; now=[q for q in g if a<=q[0]<a+1200]; old={(q[1]>>4,q[3]>>4) for q in g if a-12000<=q[0]<a+1200}
                    O.append(dict(b=b,s=s,p=p,t=a,at=[q[1:4] for q in now],goals=[(q[0]-a,q[1:4],q[4]) for q in now],old=old,stuck=m[6]))
    pickle.dump(O,open('old.p','wb')); d=collections.defaultdict(lambda:[9**9,-9**9,9**9,-9**9,0])
    for o in O:
        k=(o['s'],o['b'],o['p']); 
        for x,y,z in o['at']: d[k][0]=min(d[k][0],x);d[k][1]=max(d[k][1],x);d[k][2]=min(d[k][2],z);d[k][3]=max(d[k][3],z)
        d[k][4]+=1
    for k,v in sorted(d.items()): print(*k,v)
