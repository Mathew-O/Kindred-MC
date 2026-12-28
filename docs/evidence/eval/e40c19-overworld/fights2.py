# Run: python3 fights2.py <e40c18 run> <e40c19 run>.
# Overworld fights by batch: how they end, health lost from start to end; e40c19 split by F-25c6i33's line in the fight.
import re,glob,collections,sys
PORT=re.compile(r"\]: (\w+) steps through the portal from (overworld|the_nether|the_end)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
START=re.compile(r"\]: (\w+) fight starts with (\w+): health ([\d.]+), food (\d+)")
ENDF=re.compile(r"\]: (\w+) fight ends (\w+).*?health ([\d.]+)")
def go(d,mark='F-25c6i33'):
    R=collections.defaultdict(list)
    for c in glob.glob(f"{d}/*/console.txt"):
        dim={}; op={}
        for l in open(c,errors='replace'):
            m=PORT.search(l)
            if m: dim[m[1]]='the_nether' if m[2]=='overworld' else 'overworld'; continue
            m=DIED.search(l)
            if m:
                p=m[1]
                if p in op: s=op.pop(p); R[s[2]].append((s[0],s[1],0.0,'DIED'))
                dim[p]='overworld'; continue
            m=START.search(l)
            if m and dim.get(m[1],'overworld')=='overworld': op[m[1]]=[m[2],float(m[3]),False]; continue
            m=ENDF.search(l)
            if m and m[1] in op: s=op.pop(m[1]); R[s[2]].append((s[0],s[1],float(m[3]),m[2])); continue
            if mark in l:
                for p in op:
                    if f"{mark}: {p} " in l: op[p][2]=True
    return R
for b,d in (('e40c18',sys.argv[1]),('e40c19',sys.argv[2])):
    R=go(d)
    for k,v in R.items():
        if not v: continue
        e=collections.Counter(x[3] for x in v); lost=sum(max(0,x[1]-x[2]) for x in v)/len(v)
        print(b,'i33' if k else 'no i33',len(v),'ends',dict(e),'health lost a fight',round(lost,2),'hurt 6+',sum(x[1]-x[2]>=6 for x in v))
