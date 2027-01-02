import sys,re,statistics as st; sys.path.insert(0,'/tmp/claude-0/s/972100221791/scratchpad'); from r27b import load
W=[f'e27b_{i}' for i in range(1,11)]+[f'r27ca{i}' for i in range(1,6)]+[f'r27cc{i}' for i in range(1,6)]+[f'r27cd{i}' for i in range(1,11)]
M=[f'e27m_{i}' for i in range(1,11)]+[f'r27ma{i}' for i in range(1,6)]+[f'r27mc{i}' for i in range(1,6)]+[f'r27md{i}' for i in range(1,11)]
# ticks a second: from the anchors
rate=[]
for f in W+M:
    o,P,N,out=load(f); A=[(s,t) for s,t,*_ in P if t]
    if A and A[-1][0]-A[0][0]>5: rate.append((A[-1][1]-A[0][1])/(A[-1][0]-A[0][0]))
print('ticks a console second, median %.0f (%.0f to %.0f), from %d plays'%(st.median(rate),min(rate),max(rate),len(rate)))
def cross(f):
    o,P,N,out=load(f); r=[]
    for i,p in enumerate(P):
        if 3<=p[2]<=6 and 21<=p[4]<=23:
            for q in P[i+1:]:
                if 3<=q[2]<=6 and 20<=q[4]<=24: break      # still there: count from its last place
                r.append((q[0]-p[0], q[2]>=7, bool([n for n in N if n[0]>i and n[0]<=i+2 and n[3]=='REFUSED']),(p[2:5],q[2:5]))); break
    return r
for nm,fs in (('with',W),('main',M)):
    a=[(f,)+c for f in fs for c in cross(f)]
    e=[x for x in a if x[2]]; print(nm,'leaves the west side eastward',len(e),'times in',len({x[0] for x in e}),'plays; seconds to the next place across:',sorted(x[1] for x in e),'| turned back west/elsewhere',len(a)-len(e))
    if nm=='with':
        r=[x for x in e if x[3]]; print('   of those right after a refusal:',len(r),sorted(x[1] for x in r),[x[0] for x in r])
