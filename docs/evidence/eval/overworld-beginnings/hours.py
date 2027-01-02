# The lead's first question for the kit-iron group: Overworld hours, not hungry, and deaths an hour, in (a) a later life at
# armour 0 at its kit's steps, (b) a first life at armour 0 out for iron (the Iron stage's iron steps), (c) a later life with
# its chestplate on (armour 6 or more: at its kit's steps, and anywhere). Armour by the player's last line naming it ("armour
# N" or "armour N piece(s) M point(s)"), 0 from each death. A step is the player's goal; hungry is "hurt and out of food" in
# it, or a death of RUNNER 2's hungry shape. Run beside begin.json: python3 hours.py <e40c18 run> <e40c19 run> <e40c20 run>
import re,glob,json,collections,sys,csv
RUN={'e40c18':sys.argv[1],'e40c19':sys.argv[2],'e40c20':sys.argv[3]}
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
GOAL=re.compile(r"\]: (\w+) goal at -?\d+ -?\d+ -?\d+: (.*)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
PORT=re.compile(r"\]: (\w+) steps through the portal from (overworld|the_nether|the_end)")
ARM=re.compile(r"\]: (?:F-\w+: )?(\w+) .*?armour (\d+)(?: piece\(s\) (\d+) point)?")
IRON=re.compile(r"Mine iron ore|iron ore at|Branch mine for iron|Dig down toward iron|Tunnel past liquid toward iron")
def state(life,arm,goal):
    if 'hurt and out of food' in goal: return None
    kit="Nether trip's kit" in goal
    if life>1 and arm==0 and kit: return 'a'
    if life==1 and arm==0 and IRON.search(goal) and not kit: return 'b'
    if life>1 and arm>=6: return 'c-kit' if kit else 'c-other'
    return None
H=collections.Counter()
for b,d in RUN.items():
    for c in glob.glob(f"{d}/*/console.txt")+glob.glob(f"{d}/*/*/console.txt"):
        last={}; life=collections.Counter(); arm={}; goal={}; dim={}
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m:
                p,t=m[1] or m[3],int(m[2] or m[4])
                if p in last and dim.get(p,'o')=='o':
                    s=state(life[p]+1,arm.get(p,0),goal.get(p,''))
                    if s: H[s]+=t-last[p]
                last[p]=t
            m=DIED.search(l)
            if m: life[m[1]]+=1; arm[m[1]]=0; dim[m[1]]='o'; continue
            m=PORT.search(l)
            if m: dim[m[1]]='n' if m[2]=='overworld' else 'o'; continue
            m=GOAL.search(l)
            if m: goal[m[1]]=m[2]; continue
            m=ARM.search(l)
            if m: arm[m[1]]=int(m[3] if m[3] else m[2])
R=json.load(open('begin.json'))
arm={}
for f in ('../wtow/docs/evidence/eval/e40c18-overworld/both.csv','d19.csv','d20.csv'):
    for r in csv.DictReader(open(f)): arm[(r['batch'],r['seed'],r['player'],r['tick'])]=int(r['armour'] or 0)
D=collections.Counter()
for r in R:
    if 'too hungry' in r['shape']: continue
    s=state(r['life'],arm.get((r['batch'],r['seed'],r['player'],str(r['tick'])),0),r['goal'])
    if s: D[s]+=1
for s in ('a','b','c-kit','c-other'):
    h=H[s]/72000
    print(s,'hours',round(h,1),'deaths',D[s],'an hour',round(D[s]/h,2) if h else None)
