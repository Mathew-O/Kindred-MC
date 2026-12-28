# F-25c6p9's mark, read: players with more than two "treed spell given up" at one place, their minutes treed there and
# how the stay ended. python3 giveups.py [--N: more than N, default 2] <batch>=<run folder> ...
import re,glob,sys,collections
MORE=int(sys.argv[1][2:]) if sys.argv[1].startswith('--') else 2
for arg in [a for a in sys.argv[1:] if not a.startswith('--')]:
    b,d=arg.split('=')
    for c in sorted(glob.glob(f"{d}/*/console.txt")+glob.glob(f"{d}/*/*/console.txt")):
        seed=c.split('/')[-2]; tick={}; G=collections.defaultdict(list); S=collections.defaultdict(list)
        for l in open(c,errors='replace'):
            m=re.search(r"\]: (?:F-\w+: )?(\w+) .*?(?:\(tick (\d+)\)|at tick (\d+))",l)
            if m: tick[m[1]]=int(m[2] or m[3])
            g=re.search(r"\]: (\w+) treed spell given up at (-?\d+, -?\d+, -?\d+) after (\d+) ticks",l)
            if g: G[(g[1],g[2])].append(tick.get(g[1],0))
            o=re.search(r"\]: (\w+) treed spell over at (-?\d+, -?\d+, -?\d+) after (\d+) ticks",l)
            if o: S[(o[1],o[2])].append(int(o[3]))
        for k,v in G.items():
            if len(v)>MORE: print(b,seed,k[0],k[1],'give-ups',len(v),'treed minutes there',round(sum(S[k])/1200,1),'ticks',min(v),'to',max(v))
