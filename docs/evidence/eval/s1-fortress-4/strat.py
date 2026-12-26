"""Exact one-sided test within worlds (s1-fortress-4): the chance, shuffling the sides inside each world, of the change having as few as it had, or fewer.
strat.py '4,1,5,7' '7,2,7,9' 9  (the change's runs by world, the base's, runs a world a side)"""
import sys
from math import comb
def p(a,b,n):
    d={0:1.0}
    for x,y in zip(a,b):
        t=x+y; h={k:comb(n,k)*comb(n,t-k)/comb(2*n,t) for k in range(max(0,t-n),min(n,t)+1)}; e={}
        for s,q in d.items():
            for k,r in h.items(): e[s+k]=e.get(s+k,0)+q*r
        d=e
    return sum(q for s,q in d.items() if s<=sum(a)+1e-9)
if __name__=='__main__':
    a,b=[list(map(int,s.split(','))) for s in sys.argv[1:3]]; print(round(p(a,b,int(sys.argv[3])),4))
