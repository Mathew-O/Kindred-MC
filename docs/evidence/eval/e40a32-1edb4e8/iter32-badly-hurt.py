"""E-40 iteration 32 (lead, 2026-12-15): "Badly hurt" fight break-offs without a retreat line, per seed and player.

A break-off is a player's "native_fight CANCELLED: Badly hurt; break off the fight" outcome line. It counts as
"without a retreat" when none of that player's lines in the next 100 ticks (by the console clock, as in
iter27-counts.py) is a native_retreat outcome, a "hazard spell at" line, or a goal line whose step names "Back off",
"Retreat", "Flee", "Take cover" or "Run". A run is a stretch of such break-offs of one player with no other goal step
between them; its length and whether a death line of that player follows within 200 ticks are given.
Usage: python3 -I iter32-badly-hurt.py <build>...
"""
import re,sys,glob,collections
src=open(__file__.rsplit('/',1)[0]+'/iter27-counts.py').read(); ns={}; exec(src[:src.index('def night')],ns); clock=ns['clock']
BH=re.compile(r'\]: (\w+) native_fight CANCELLED: Badly hurt')
RET=re.compile(r'\]: (\w+) (?:native_retreat |hazard spell at |goal at -?\d+ -?\d+ -?\d+: .*(?:Back off|Retreat|Flee|Take cover|\bRun\b))')
GOAL=re.compile(r'\]: (\w+) goal at -?\d+ -?\d+ -?\d+: (.*)$')
DEATH=re.compile(r'\]: (\w+) (was slain|was shot|was blown|was killed|drowned|fell|burned|went up in flames|tried to swim|walked into|suffocated|starved|froze|hit the ground|blew up|was fireballed|withered|discovered)')
print('| Build | Seed | Player | Break-offs | Without a retreat | Longest run | Runs ending in a death within 200 ticks |\n'+'| --- '*7+'|')
for b in sys.argv[1:]:
    for f in sorted(glob.glob(f'/home/user/Kindred-MC/run/eval/{b}/*/console.txt'),key=lambda p:p.split('/')[-2]):
        seed=f.split('/')[-2]; ev=[]
        for l,k in clock(open(f,errors='replace').read().splitlines()):
            if k is None: continue
            m=BH.search(l)
            if m: ev.append((k,m[1],'bh')); continue
            m=RET.search(l)
            if m: ev.append((k,m[1],'ret')); continue
            m=DEATH.search(l)
            if m and ' goal at ' not in l and ' died at ' not in l: ev.append((k,m[1],'death')); continue
            m=GOAL.search(l)
            if m and 'Fight ' not in m[2] and 'fight back' not in m[2]: ev.append((k,m[1],'goal'))
        per=collections.defaultdict(lambda:[0,0,0,0]); runs=collections.defaultdict(list); cur={}
        for i,(k,p,t) in enumerate(ev):
            if t=='bh':
                per[p][0]+=1
                if not any(p2==p and t2=='ret' and 0<k2-k<=100 for k2,p2,t2 in ev[i+1:i+400]):
                    per[p][1]+=1; cur.setdefault(p,[]).append((i,k))
                    continue
            if p in cur and t in ('goal','ret','death','bh'): runs[p].append(cur.pop(p))
        for p,r in cur.items(): runs[p].append(r)
        for p,rs in runs.items():
            for r in rs:
                per[p][2]=max(per[p][2],len(r)); i,k=r[-1]
                if any(p2==p and t2=='death' and 0<=k2-k<=200 for k2,p2,t2 in ev[i+1:i+400]): per[p][3]+=1
        for p,(n,w,lg,d) in sorted(per.items()):
            print(f'| {b} | {seed} | {p} | {n} | {w} | {lg} | {d} |')
