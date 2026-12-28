# The 50 Nether deaths of e40c18 and e40c19 as NETHER LAVA's two pages list them (taken over, not read again): for each,
# what the player was doing 200 ticks before (its last goal line at or before), and which rows' lines came in its last 1,200
# ticks. Run: python3 nether.py <e40c18 run> <e40c19 run> e40c18.md e40c19.md
import re,sys,json,collections
RUN={'e40c18':sys.argv[1],'e40c19':sys.argv[2]}
D=[]
for b,md in (('e40c18',sys.argv[3]),('e40c19',sys.argv[4])):
    for l in open(md):
        m=re.match(r"\| (\d+) (Kindred|Sol|Echo) (\d+) \| (.*)",l)
        if m and (b,m[1],m[2],int(m[3])) not in [(x['b'],x['seed'],x['p'],x['t']) for x in D]:
            D.append(dict(b=b,seed=m[1],p=m[2],t=int(m[3]),row=' | '.join(c.strip() for c in m[4].split('|') if c.strip())))
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
IDS=re.compile(r"\b(F-25c6(?:n3[2-9]|n4\d|i2\d|i3\d|p8|p10|p1|p2|k30|i17|i18|n19|n20|n27))\b")
cache={}
for d in D:
    c=f"{RUN[d['b']]}/{d['seed']}/console.txt"
    if c not in cache: cache[c]=open(c,errors='replace').read().split('\n')
    L=cache[c]; last=0; goal200=None; ids=collections.Counter()
    for l in L:
        m=TICK.search(l)
        if m and (m[1] or m[3])==d['p']: last=int(m[2] or m[4])
        if last>d['t']: break
        if f"]: {d['p']} goal at" in l and last<=d['t']-200: goal200=l.split(': ',2)[-1][:110]
        if d['t']-1200<=last<=d['t'] and d['p'] in l[:140]:
            for i in IDS.findall(l): ids[i]+=1
    d['doing200']=goal200; d['lines']=dict(ids)
json.dump(D,open('nether.json','w'),indent=1)
print(len(D),collections.Counter(d['b'] for d in D))
for d in D: print(d['b'],d['seed'],d['p'],d['t'],'|',d['row'][:70],'| 200 before:',(d['doing200'] or '')[len('X goal at '):][:80],'|',d['lines'])
