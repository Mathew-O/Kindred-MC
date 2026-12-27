"""Sol's moments: out of the water, by its goal lines: no more than one in twenty "Get out of the water", "up for air" or "Climb out of the water" in the last half of the watch, and alive to its end."""
import re,sys,collections
for f in sys.argv[1:]:
    who={};G=collections.defaultdict(list)
    for l in open(f,errors='replace'):
        m=re.search(r'Replay timing \(F-27a10\): (\S+) run',l)
        if m: last=m[1]
        m=re.search(r'\) (R[0-9a-f]{7}_\d) goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m: G[m[1]].append((int(m[3]),m[5]))
        m=re.search(r'\((?:Kindred|Minecraft)\) .*?(R[0-9a-f]{7}_\d)',l)
        if m and m[1] not in who and 'last' in dir(): who[m[1]]=None
    q=re.findall(r'at tick (\d+)',open(f,errors='replace').read())
    text=open(f,errors='replace').read()
    for p,g in G.items():
        dead=bool(re.search(r'\b'+p+r' died at',text))
        h=g[len(g)//2:]; w=sum(bool(re.search('out of the water|up for air|in deep water',x)) for _,x in h); a=sum('up for air' in x for _,x in g)
        print(f.split('/')[-1],p,'goals',len(g),'up for air in all',a,'water goals in the last half',w,'of',len(h),'ends',g[-1],'DEAD' if dead else 'OUT' if w*20<=len(h) else 'IN')
