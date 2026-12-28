"""Which gametest classes' CI logs show a way to, into or home by a Nether portal, or a crossing. python3 byclass.py GAMETEST_SRC SHARDLOG...
Each line goes to the class whose test batch runs then, by the batch's name in the sources."""
import re,sys,collections
from pathlib import Path
B={}
for f in Path(sys.argv[1]).glob('*.java'):
    t=f.read_text()
    con=dict(re.findall(r'static final String (\w+) = "([^"]+)"',t))
    for b in re.findall(r'batchId = ("[^"]+"|\w+)',t): B[b.strip('"') if b[0]=='"' else con.get(b,b)]=f.stem
W=re.compile(r'(Walk|Step up|Make a way|makes a way|make a way|dig down|Dig down|climbs up|walk) (in)?to the portal|steps through the portal|[Tt]hrough the portal|Wait in the portal|crossing held|turns back toward|to the portal from|its portal at|way home in the Nether|ortal: light it|in the portal|goes home|own portal|told it of at')
hit=collections.Counter(); ex={}; ran=set(); unk=collections.Counter()
for f in sys.argv[2:]:
    cur=None
    for l in open(f,errors='replace'):
        m=re.search(r"Running test batch '([^']+?)(?::\d+)?'",l)
        if m:
            cur=B.get(m[1]); 
            if cur: ran.add(cur)
            else: unk[m[1]]+=1
            continue
        if cur and W.search(l) and 'Fixture ' not in l: hit[cur]+=1; ex.setdefault(cur,re.sub(r'^\[[^]]*\] \[[^]]*\] (\([^)]*\) )?','',l.strip())[:130])
print(len(ran),'classes ran,',len(hit),'with such a line; batches of no known class:',len(unk),list(unk)[:8])
for c,n in sorted(hit.items()): print(n,c,'|',ex[c])
