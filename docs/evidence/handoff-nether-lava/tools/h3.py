import re,sys,collections
from cr import read,SEEDS
a=sys.argv[1]; K=re.compile(r'(saw animals|sees? .*(cow|pig|sheep|chicken|rabbit)|game at|strikes|hunt|Hunt|animals? in sight|fish|Fish|rod|cod|salmon|picked up .*(beef|pork|mutton|chicken|rabbit|cod|salmon|apple|berries|bread|flesh|wheat|carrot|potato|kelp|melon)|water|food floor: .*(up at|look|spent)|its look|own look|F-25c4e[jyn]|crossing held: (gained|given)|ended:|errand|flesh|berr|wheat|farm|village|hay)')
SK=re.compile(r'(not offered|asked again|goal at|Get out of the water|native_goto|deep water|food in the bag|netherite|crossing held: nothing|bucket|planned a way|hurt fast|nothing: |cooldown|native_break|native_)')
for s in SEEDS:
    L,tick,X,H=read(a,s)
    for x in X:
        if not(x['held'].startswith('none') and x['food']<18 and x['fate'].startswith('DIED')): continue
        h=x['hold']; p=x['p']; i0=h['i0'] if h else x['i']-60000
        print(f"\n### {s} {p} crosses {x['t']} food {x['food']}")
        seen=collections.Counter()
        for i in range(i0,x['i']+1):
            l=L[i]
            if p in l[:40] and K.search(l) and not SK.search(l):
                key=re.sub(r'[-\d.]+','#',l)[:90]; seen[key]+=1
                if seen[key]<=3: print('  ',tick(i),l[:260])
        print('   REPEATS',[(v,k) for k,v in seen.most_common(6) if v>3])
