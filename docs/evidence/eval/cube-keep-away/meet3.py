# question 3: every meeting in which the rule acts, by how main's player came out of it; one line a meeting
import pickle
M=pickle.load(open('meet2.pkl','rb')); n=dict(all=len(M),within8=0,act=0)
out=[]
for m in M:
    near=[x for x in m['g'] if x[2] and 3.5<x[1]<=8]; n['within8']+=bool(near)
    a=m['act']
    kind='acts' if a else 'size unknown' if near and m['un'] else 'weighed won' if near else 'never within 8'
    dead=bool(m['death']); mn=m['hmin']
    res='dead' if dead else 'fell to 10 or less, lived' if mn is not None and mn<=10 else 'above 10'
    out.append((kind,res,bool(m['sizes']),m))
import collections
C=collections.Counter((k,r,'fought' if f else 'not fought') for k,r,f,m in out)
print(n); [print(k,v) for k,v in sorted(C.items())]
for k,r,f,m in out:
    if (k,r)==('acts','above 10') or k=='size unknown' and r=='above 10': print(k,m['b'],m['s'],m['p'],m['a'],m['z']-m['a'],'sizes',sorted(m['sizes'].values(),reverse=True),'min',m['hmin'],'nearest',min(x[1] for x in m['g']))
