import sys,re,math,json,glob,collections,bisect;sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T
from pathlib import Path
HP=re.compile(r'\bhealth ([\d.]+)|\bat ([\d.]+) health|\(([\d.]+) health'); FD=re.compile(r'\bfood (\d+)\b')
FB=re.compile(r'fight back|Take cover|[Bb]ack off|outmatched|Run from|heal before')
def offs(d):
    v=sorted((j['tick'],(j['timeOfDay']-j['tick'])%24000) for f in d.glob('replays/*/*/replay.json') for j in [json.loads(f.read_text())])
    return v
def kind(w):
    if re.search(r'Wait for daylight|Hole up|Asleep|Sleep in|seal|Seal|heal before going on|Dig in for the night|bed for the night|Close',w): return 'shut in'
    if FB.search(w): return 'fighting'
    if re.search('waiting for a feasible step',w): return 'standing'
    if re.search(r'[Cc]limb|Head back up|its own way back',w) and not re.search('Climb toward coal|Climb to the cave|Climb toward (iron|lava)',w): return 'climbing'
    if re.search(r'out of the water|stuck in a wall|out of the wall',w): return 'water or wall'
    return 'working'
def run(root):
    for d in sorted(Path(root).iterdir()):
        if not (d/'eval-result.json').exists(): continue
        V=offs(d); pl=T.players(d)
        sl=sorted(t for n,p in pl.items() for t,x in p.lines if 'Asleep in its bed' in x and 'COMPLETED' in x)
        # offset between replays: where it changes, the change is at the last sleep between them
        def off(t,_c={}):
            if t in _c: return _c[t]
            i=bisect.bisect_right([a for a,_ in V],t); lo=V[i-1] if i else (0,0); hi=V[i] if i<len(V) else None
            if hi is None: r=lo[1] if not [s for s in sl if lo[0]<s<=t] else None
            elif abs(hi[1]-lo[1])<30 or abs(hi[1]-lo[1])>23970: r=lo[1]
            else:
                # morning at each candidate: the sleep whose jump lands at dawn with the later offset
                c=[s for s in sl if lo[0]<=s<=hi[0]]
                r=None
                g=[s for s in c if (s+hi[1])%24000<1500 or (s+hi[1])%24000>23400]
                r=(hi[1] if t>=g[-1] else lo[1] if len({(s//600) for s in c})<=3 else None) if g else None
            _c[t]=r; return r
        yield d,pl,V,off
