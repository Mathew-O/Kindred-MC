from cube import *
C=collections.Counter(); mins=[]
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    W=world(b,s)
    for p in PL:
      ev=W[p]; X=[x[0] for x in ev if x[1]=='X']; cube=[x[0] for x in ev if x[1]=='C' or x[1]=='K' and x[2]<=16]; ep=[]
      for t in cube:
        if ep and t-ep[-1][1]<=300: ep[-1][1]=t; ep[-1][2]+=1
        else: ep.append([t,t,1])
      for t0,t1,n in ep:
        C['fights']+=1; h=[v for t,k,v,_ in ev if k=='H' and t0<=t<=t1+20]
        d=[x for x in X if t0<=x<=t1+600]; C['died within 600']+=bool(d)
        if not h:
          g=[(t,v) for t,k,v,_ in ev if k=='H' and t<t0]; C['no health in it: last known before 10 or less' if g and g[-1][1]<=10 else 'no health in it: over 10 before']+=1; continue
        if min(h)<=10: C['10 or less']+=1; C['10 or less, died']+=bool(d); 
        if min(h)<=10 and not d: print(b,s,p,t0,t1,'min',min(h),'n',n)
        if not d: mins.append(min(h))
print(C); mins.sort(); print(len(mins),mins[:15])
