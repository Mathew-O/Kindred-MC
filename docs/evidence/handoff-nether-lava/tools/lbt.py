import re,sys,collections
S='/tmp/claude-0/s/972100221791/scratchpad'
def name(i):
    h=0
    for c in i: h=(h*31+ord(c))&0xffffffff
    return f"R{h&0xfffffff:x}_1"
IDS='sol-129033 kindred-80037 sol-272973 kindred-130510 echo-131505 kindred-227731'.split()
for tag in sys.argv[2:]:
    print('==',tag); R=collections.defaultdict(list)
    for n in range(1,int(sys.argv[1])+1):
        try: L=open(f'{S}/runs/{tag}{n}.log',errors='replace').read()
        except OSError: continue
        for i in IDS:
            m=re.search(r'Lava block \('+i+r'\): (\w+); first out and standing at (-?\d+) on (-?[\d.]+) health; (\d+) ticks in lava, the last at (\d+); (\w+) after (\d+), health ([-\d.]+)',L)
            d=re.search(name('f25c6n36-'+i)+r' died at',L)
            R[i].append(f'{m[1][0]} out{m[2]}@{float(m[3]):.0f} lava{m[4]} end{float(m[8]):.0f}' if m else ('DEAD' if d else '?'))
        for g in ('Lavabank','Lavabare'):
            m=re.search(r'Lava block \('+g+r'\): (.*?);.*? (\d+) in lava, the last at \d+; health ([\d.]+)',L); R[g].append(f'{m[1][:4]} lava{m[2]} hp{m[3]}' if m else '?')
    for k,v in R.items(): print(f'{k:15}',' | '.join(v))
