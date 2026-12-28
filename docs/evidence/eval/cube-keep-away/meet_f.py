import math
def after(d,a): return d*(1-min(20,max(a/5,a-d/2))/25)   # vanilla, toughness left out
def blow(sz,a): return after(6 if sz>=4 else 4 if sz>=2 else 3,a)
def lost(h,a,sw,cubes):
    n=0;hit=0
    for sz,bh in cubes: n+=math.ceil(bh/after(sw,3*sz)-1e-9); hit=max(hit,blow(sz,a))
    return h-n*hit<6
SW={'wooden':4,'stone':5,'iron':6,'diamond':7,'golden':4,'netherite':8}
