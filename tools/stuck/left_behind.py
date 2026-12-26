"""left_behind.py CONSOLE.gz ... : time stood still with a step up beside it that its own fallback climb had set aside (F-25c6k23).
A stay: 200 ticks or more in one cell, by the player's goal lines, in which the plan had nothing ("waiting for a feasible step") or the climb was
refused a wall (F-25c6j2). Counted when, as it began, a cell one up and one across had been climbed from by "Climb to find another way" under 2,400 ticks before.
Consoles give goal lines only when the goal's words change, so a few steps are missed; that the step was open is not in them."""
import re,sys,gzip,collections,os
G=re.compile(r'\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)'); W=re.compile(r'\]: (\w+) digs \(diagnostic\): climb: to the wall from (-?\d+), (-?\d+), (-?\d+) back .*refused')
T=re.compile(r'asked again at tick (\d+)|\(tick (\d+)\)'); C=re.compile(r'^\[(\d\d):(\d\d):(\d\d)\]')
tot=collections.Counter()
for f in sys.argv[1:]:
    seed=os.path.basename(f).split('.')[0]; tick=0; last=collections.defaultdict(dict); cur={}; out=[]
    def end(w):
        c=cur.pop(w,None)
        if c and c['stuck'] and tick-c['t']>=200: out.append((w,c['p'],c['t'],tick-c['t'],c['marked']))
    for l in gzip.open(f,'rt',errors='replace'):
        m=T.search(l)
        if m: tick=max(tick,int(m[1] or m[2]))
        m=G.search(l) or W.search(l)
        if not m: continue
        w=m[1]; p=tuple(map(int,m.group(2,3,4))); words=m[5] if m.re is G else 'refused'
        if w not in cur or cur[w]['p']!=p:
            end(w)
            near=[tick-last[w][q] for q in ((p[0]+a,p[1]+1,p[2]+b) for a,b in ((1,0),(-1,0),(0,1),(0,-1))) if q in last[w] and tick-last[w][q]<2400]
            cur[w]={'p':p,'t':tick,'stuck':False,'marked':len(near)}
        if words=='refused' or 'waiting for a feasible step' in words: cur[w]['stuck']=True
        if 'no way on from here - Climb to find another way' in words: last[w][p]=tick
    for w in list(cur): end(w)
    by=collections.defaultdict(lambda:[0,0,0,0,collections.Counter()])
    for w,p,t,d,k in out:
        b=by[w]; b[0]+=1; b[1]+=d
        if k: b[2]+=1; b[3]+=d; b[4][p]+=d
    for w,b in sorted(by.items()):
        tot['all']+=b[1]; tot['marked']+=b[3]; tot['n']+=b[2]
        if b[3]>=1200: print(f"{seed:9} {w:8} stood with nothing {b[1]/1200:6.1f} min in {b[0]:3} stays; beside its own set-aside step {b[3]/1200:6.1f} in {b[2]:3}; most at {b[4].most_common(1)[0][0]} {b[4].most_common(1)[0][1]/1200:.1f}")
print({k:round(v/1200,1) if k!='n' else v for k,v in tot.items()})
