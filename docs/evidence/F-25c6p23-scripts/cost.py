# F-25c6p23's cost, from the same games: (1) three more iron: in one life, from a "Mine iron ore (h/w)" goal to the first such
# goal with h+3 or more; (2) golden boots: from F-25c6p8's first gold line of a life ("mines the gold on its way" or "gold on
# its way") to "Craft golden boots" done. Ticks are the player's own last "at tick" line. Run: python3 cost.py <run> ...
import re,sys,glob,statistics
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
HAVE=re.compile(r"\]: (\w+) goal at .*Mine iron ore \((\d+)/(\d+)\)")
GOLD=re.compile(r"\]: (\w+) F-25c6p8: (?:mines the gold on its way|gold on its way)")
BOOTS=re.compile(r"\]: (\w+) native_craft COMPLETED \[Craft golden boots\]")
three=[];boots=[]
for run in sys.argv[1:]:
    for c in glob.glob(f"{run}/*/console.txt"):
        last={};seen={};g={}
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m: last[m[1] or m[3]]=int(m[2] or m[4])
            m=DIED.search(l)
            if m: seen.pop(m[1],None); g.pop(m[1],None); continue
            m=HAVE.search(l)
            if m:
                p,h=m[1],int(m[2]); t=last.get(p,0); s=seen.setdefault(p,{})
                for h0,t0 in list(s.items()):
                    if h>=h0+3: three.append(t-t0); s.pop(h0)
                s.setdefault(h,t)
            m=GOLD.search(l)
            if m: g.setdefault(m[1],last.get(m[1],0))
            m=BOOTS.search(l)
            if m and m[1] in g: boots.append(last.get(m[1],0)-g.pop(m[1]))
q=lambda v:(len(v),statistics.median(v),statistics.quantiles(v,n=4)) if len(v)>3 else (len(v),v)
print('three more iron (ticks): n, median, quartiles',q(three))
print('golden boots from the first gold line of a life (ticks): n, median, quartiles',q(boots))
