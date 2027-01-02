import pickle,collections
# Each minute sorted: could it leave on foot, was the new ground inside the reach from home.
O=pickle.load(open('why.p','rb')); C=collections.defaultdict(list)
for x in O:
    b,s,p,t,c,w,st,a,hn,ha,w16,cl=x
    if w[0]!='new ground': k='cannot leave on foot: '+w[0]
    elif w[3][1]>=1000: k='new ground in the reach'
    else: k='new ground, but past the reach'
    C[k].append(x)
for k,X in C.items():
    print(k,len(X),'turning',sum(bool(x[4]) for x in X),'stuck',sum(x[6] for x in X),'games',len({x[:2] for x in X}),'players',collections.Counter((x[0],x[1],x[2]) for x in X).most_common(9))
    T=collections.Counter()
    for x in X:T.update(x[4])
    print('    turns',dict(T),'steps to it',sorted(x[5][1] for x in X if x[5][1])[len([1 for x in X if x[5][1]])//2] if any(x[5][1] for x in X) else None)
