# F-25c6p26: treed spells in which the step down its own pillar (F-25c6p9) was refused by "No owned tool can harvest", by
# place, with their treed minutes. python3 notool.py <batch>=<run folder> ...
import re,glob,sys,collections
for arg in sys.argv[1:]:
    b,d=arg.split('=')
    for c in sorted(set(glob.glob(f"{d}/*/console.txt")+glob.glob(f"{d}/*/*/console.txt"))):
        if '/s505/' in c: continue
        seed=re.findall(r'(\d+)/console.txt',c)[0]
        cur={}; P=collections.defaultdict(lambda:[0,0,0,None])
        for l in open(c,errors='replace'):
            s=re.search(r"\]: (\w+) treed spell at (-?\d+, -?\d+, -?\d+) in ",l)
            if s: cur[s[1]]=[s[2],False]
            r=re.search(r"\]: (\w+) native_break refused: No owned tool can harvest minecraft:(\w+) \[Out of the hoglin's reach: down a block of its own\]",l)
            if r and r[1] in cur: cur[r[1]][1]=True; P[(r[1],cur[r[1]][0])][3]=r[2]
            o=re.search(r"\]: (\w+) treed spell over at (-?\d+, -?\d+, -?\d+) after (\d+) ticks",l)
            if o and o[1] in cur:
                k=(o[1],cur[o[1]][0])
                if cur[o[1]][1]: P[k][0]+=1; P[k][1]+=int(o[3])
                del cur[o[1]]
            g=re.search(r"\]: (\w+) treed spell given up at",l)
            if g and g[1] in cur and cur[g[1]][1]: P[(g[1],cur[g[1]][0])][2]+=1
        for (p,at),(n,t,gu,blk) in P.items():
            if n: print(b,seed,p,at,'spells',n,'minutes',round(t/1200,1),'give-ups',gu,'block',blk)
