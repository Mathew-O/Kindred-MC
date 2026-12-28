"""Every fishing of twenty games: how long, how it ended, what was picked up, how high it stood."""
import re,collections,sys,os
from win import L,R
G=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)'); E=re.compile(r'^(\w+) native_fish (\w+)(?:: (.*?))? \[Fish for food\]'); PK=re.compile(r'^(\w+) picked up (\d+) minecraft:(\w+)')
def casts(b,s):
    ev,r=L(b,s); st={};out=[];pk=collections.defaultdict(list);last={}
    for t,x in ev:
        m=PK.match(x)
        if m: pk[m[1]].append((t,m[3]))
    for t,x in ev:
        m=G.match(x)
        if m:
            f=m[5].endswith('Fish for food') or 'Fish for food' in m[5]
            if f: st[m[1]]=(t,int(m[3]),m[5])
            last[m[1]]=(t,int(m[3]),m[5]); continue
        m=E.match(x)
        if m:
            a=st.pop(m[1],None)
            if a is None: # given again with no new goal line
                a=(prev.get(m[1],t) if (prev:=globals().setdefault('PV',{})) is not None else t,last.get(m[1],(0,0,''))[1],last.get(m[1],(0,0,''))[2])
            globals().setdefault('PV',{})[m[1]]=t
            got=[i for u,i in pk[m[1]] if t-60<=u<=t+60 and i not in('cobblestone','dirt','cobbled_deepslate','diorite','granite','andesite','gravel','tuff','raw_copper')]
            out.append((b,s,m[1],a[0],t,a[1],m[2],(m[3] or '')[:44],got[:2],a[2][:70]))
    return out
if __name__=='__main__':
    A=[]
    for b in('c17','c18'):
        for s in sorted(os.listdir(R+b)):
            if s!='z': A+=casts(b,s)
    import pickle; pickle.dump(A,open('casts.p','wb'))
    FOOD={'cod','salmon'}
    for b in('c17','c18'):
        for nm,f in(('Y 55 and up',lambda y:y>=55),('below Y 55',lambda y:y<55)):
            X=[a for a in A if a[0]==b and f(a[5])]; D=[a[4]-a[3] for a in X if a[6]=='COMPLETED']; D.sort()
            print(b,nm,'fishings',len(X),collections.Counter(a[6]+' '+a[7][:30] for a in X).most_common(6)); print('   completed',len(D),'median ticks',D[len(D)//2] if D else None,'quarter',D[len(D)//4] if D else None,D[3*len(D)//4] if D else None,'fish',sum(any(i in FOOD for i in a[8]) for a in X),'ticks in all',sum(a[4]-a[3] for a in X))
    W=[('202','Echo',46900,7200),('202','Echo',75240,3600),('202','Echo',88880,3600),('202','Echo',95980,3600),('606','Kindred',278160,3600),('707','Kindred',195380,3600)]
    for s,p,t,n in W:
        X=[a for a in A if a[0]=='c18' and a[1]==s and a[2]==p and a[4]>=t and a[3]<=t+n]
        print('\n',s,p,t,'fishings',len(X),'ticks in window',sum(min(a[4],t+n)-max(a[3],t) for a in X),collections.Counter(a[6]+' '+a[7][:26] for a in X))
        for a in X: print('    ',a[3]-t,a[4]-a[3],'Y',a[5],a[6],a[7],a[8],a[9][-56:])
