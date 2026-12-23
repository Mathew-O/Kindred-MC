"""s1-fortress-3's counts beside the judged number, both sides: climbs, the changes' lines, steps left running (rough), unlanded stairs, exact alive ticks, nearest named brick."""
import json,re,math
from pathlib import Path
from collections import Counter
S=Path('/tmp/claude-0/s/794323434086/scratchpad')
for b,n in(('s13a','without'),('s13b','with')):
    J=json.load(open(S/f'{b}.json')); C=Counter(); alive={}; un=[]; near8=[]; causes=Counter(); perrun={}
    for d in sorted((S/b).glob('*/e40-seed-*/*-r[12]')):
        P=J[d.name]['player']; L=[l.rstrip() for l in open(d/'console.txt',errors='replace') if re.match(r'\[\d\d:',l) and re.search(r'\]: (?:F-\w+: )?%s\b'%P,l)]; dead=None; c=Counter(); bricks=set(); near=1e9; running=None; upn=0
        for i,l in enumerate(L):
            m=re.search(r'%s died at (.*?): (.*?) \(tick (\d+)'%P,l)
            if m: dead=(int(m[3]),m[2]); 
            for k,p in(('begun','makes its way up onto the fortress'),('finished','is up on the fortress'),('given up','gives up its way up onto the fortress'),('n16 air','F-25c6n16)'),('n17 middle','moves to the middle of its step'),('n17 back','turns back to its step'),('unlanded','staircase step ended unlanded'),('stair completed','native_stair COMPLETED'),('stair refused','climbed nothing')):
                if p in l: c[k]+=1
            if 'staircase step ended unlanded' in l: un.append((d.name,i,l[34:200]))
            for m in re.finditer(r'(?:one it knows at|brick at|sees a fortress at) (-?\d+), (-?\d+), (-?\d+)',l): bricks.add(tuple(map(int,m.groups())))
            m=re.search(r'goal at (-?\d+) (-?\d+) (-?\d+):',l)
            if m: near=min(near,min((math.dist(tuple(map(int,m.groups())),x) for x in bricks),default=1e9))
            if dead: break
        home=J[d.name]['home']; alive[d.name]=dead[0] if dead else 9600; C+=c; perrun[d.name]=dict(c)
        if near<=8: near8.append(d.name)
        if dead: causes[re.sub(r'^\w+ ','',dead[1])]+=1
    print('=====',n); print(dict(C)); print('within 8 of any named brick',len(near8),near8); print('alive (death line tick)',sum(alive.values()),alive); print('causes',causes.most_common()); print('unlanded',len(un)); [print('   ',u) for u in un]; print({k:v for k,v in perrun.items() if v})
