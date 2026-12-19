import sys, re, collections
def t(s): h,m,x = map(int, s.split(':')); return h*3600+m*60+x
W=10
agg=collections.Counter(); rows=[]
for p in sys.argv[1:]:
    origins=[]; mk=collections.defaultdict(list)
    lines=open(p, errors='replace').read().splitlines()
    for line in lines:
        m = re.search(r"Corpus scene (\S+) placed at (-?\d+), (-?\d+), (-?\d+)", line)
        if m: origins.append((m.group(1), int(m.group(2)), int(m.group(4)))); continue
        m = re.match(r"\[(\d\d:\d\d:\d\d)\].*\(Kindred\) (\S+) no walkable (heading|way off) from \S+ at [^:]*?(?:: (.*?))? \(F-25c4dh6\)", line)
        if m:
            kind = 'walks' if 'route away' in line else ('fights:(a)' if 'fights, (a)' in line else ("fights:(b')" if "fights, (b')" in line else 'fights:?'))
            mk[m.group(2)].append((t(m.group(1)), kind))
    def scene(x, z):
        for n, ox, oz in origins:
            if ox <= x < ox+133 and oz <= z < oz+136: return n
    for line in lines:
        m = re.match(r"\[(\d\d:\d\d:\d\d)\].*\(Kindred\) (\S+) died at (-?\d+), -?\d+, (-?\d+): \S+ (.*?) \(tick", line)
        if not m: continue
        dt=t(m.group(1)); pl=m.group(2); cause=m.group(5)
        k = 'lava' if 'lava' in cause else ('fall' if 'fell' in cause or 'hit the ground' in cause else (cause.split(' by ')[-1].lower() if ' by ' in cause else 'other'))
        hits=[kd for (a,kd) in mk.get(pl,[]) if 0 <= dt-a <= W]
        tag = hits[-1] if hits else '-'
        agg[(k, 'marker' if hits else 'none')]+=1
        if hits: agg[(k, tag)]+=1
        rows.append((p.split('/')[-1], scene(int(m.group(3)), int(m.group(4))), pl, k, tag))
for r in rows:
    if len(sys.argv)>0 and r[4] != '-': print(*r, sep='\t')
print()
for (k,b),n in sorted(agg.items()): print(k, b, n, sep='\t')
