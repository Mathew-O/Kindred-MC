# The Overworld deaths of e40c18, e40c19 and e40c20 (RUNNER 2's deaths.csv in each), by where each began: the player's goal at
# the tick its trouble began, the last that was not a fight, a hurt or a hunger step, (the death's tick less ticks_of_trouble), the first mob it fought or was hurt by from there, day or
# night and its cover by the death's own line. Run: python3 begin.py <e40c18 run> <e40c19 run> <e40c20 run> e18.csv d19.csv d20.csv
import csv,re,sys,json,collections,glob
RUN={'e40c18':sys.argv[1],'e40c19':sys.argv[2],'e40c20':sys.argv[3]}
A=[r for f in sys.argv[4:] for r in csv.DictReader(open(f)) if r['world']=='Overworld' and r['batch'] in RUN]
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
GOAL=re.compile(r"\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)")
FOE=re.compile(r"\]: (\w+) (?:fight starts with (\w+)|hurt fast: .*?by (\w+))")
cache={}
def console(b,s):
    k=(b,s)
    if k not in cache:
        p=glob.glob(f"{RUN[b]}/{s}/console.txt")+glob.glob(f"{RUN[b]}/*{s}*/{s}/console.txt")
        cache[k]=open(p[0],errors='replace').read().split('\n')
    return cache[k]
out=[]
for r in A:
    L=console(r['batch'],r['seed']); p=r['player']; T=int(r['tick']); start=T-int(r['ticks_of_trouble'] or 0)
    last=0; goal=None; gy=None; foe=None; dl=None
    for l in L:
        m=TICK.search(l)
        if m and (m[1] or m[3])==p: last=int(m[2] or m[4])
        if f"]: {p} died at" in l and f"(tick {T}," in l: dl=l; break
        if last<=start:
            g=GOAL.search(l)
            if g and g[1]==p and not re.search(r'fight back|outmatched|heal before|hurt and out of food|^End: \w+: Out of the|Take cover|Back off|Run from',g[5]): goal=g[5]; gy=int(g[3])
        if foe is None and last>=start-100:
            f=FOE.search(l)
            if f and f[1]==p: foe=f[2] or f[3]
    day='night' if dl and ', night,' in dl else 'day'
    cover='under the sky' if dl and 'under the sky' in dl else 'under cover'
    out.append(dict(batch=r['batch'],seed=r['seed'],player=p,tick=T,cause=r['death'],trouble=int(r['ticks_of_trouble'] or 0),health=r['health_as_it_began'],
                    food=r['food_then'],life=int(r['life'] or 1),day=day,cover=cover,goal=goal or '',y=gy,foe=foe or '',shape=r['shape_if_not_reached'],
                    reached=r['reached_by'],planned=r['planned'],at_death=r['what_it_was_at']))
json.dump(out,open('begin.json','w'),indent=0)
print(len(out))
