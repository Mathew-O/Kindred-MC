"""Every minute of twenty games in which half the steps or more look for animals: chunks stood in that it had not stood in for 12,000 ticks, and whether it struck an
animal in that minute or the next."""
import sys,re,os,collections
from win import L,R
G=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
def minutes(b,s):
    ev,r=L(b,s); P=collections.defaultdict(list);H=collections.defaultdict(list);out=[]
    for t,x in ev:
        m=G.match(x)
        if m: P[m[1]].append((t,(int(m[2])>>4,int(m[4])>>4),'for animals' in m[5] and ('Explore' in m[5] or 'Cut through' in m[5])))
        m=re.match(r'(\w+) native_attack COMPLETED \[Hunt',x)
        if m: H[m[1]].append(t)
    for p,g in P.items():
        last={};w=0;cur=[];st=[q['tick'] for q in r['players'][p]['stuck']]
        for t,c,l in g+[(10**9,(0,0),False)]:
            if t//1200!=w:
                if cur and sum(a[2] for a in cur)>=len(cur)/2:
                    a0=w*1200; new=sum(1 for q in {a[1] for a in cur} if last.get(q,-10**9)<a0-12000)
                    out.append((b,s,p,a0,new,any(a0<=u<a0+2400 for u in H[p]),any(z-3600<=a0<z for z in st)))
                for a in cur: last[a[1]]=a[0]
                cur=[];w=t//1200
            cur.append((t,c,l))
    return out
if __name__=='__main__':
    A=[m for b in('c17','c18') for s in sorted(os.listdir(R+b)) if s!='z' for m in minutes(b,s)]
    for nm,f in(('none new',lambda n:n==0),('one new',lambda n:n==1),('two or more',lambda n:n>1)):
        X=[m for m in A if f(m[4])]; print(nm,'minutes',len(X),'struck',sum(m[5] for m in X),'in stuck windows',sum(m[6] for m in X))
    X=[m for m in A if m[4]==0]; print(collections.Counter((m[0],m[1],m[2]) for m in X).most_common(20)); print('games',{b:len({m[1] for m in X if m[0]==b}) for b in('c17','c18')},{b:sum(m[0]==b for m in X) for b in('c17','c18')})
