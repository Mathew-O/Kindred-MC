"""Official stuck minutes outside the long stays: each spell (3 min) by what its player's goal was in the 3,600 ticks before it, and
the latched minutes by the leg's own lines. Usage: out.py <console glob with {seed}> <eval glob with {seed}> <stays.json or -> seeds..."""
import json,re,sys,bisect,collections
def sec(t): h,m,s=map(int,t.split(':')); return h*3600+m*60+s
con,ev,stays=sys.argv[1:4]; seeds=sys.argv[4:]; L=json.load(open(stays)) if stays!='-' else []
rows=[]; latch=[]
for s in seeds:
    d=json.load(open(ev.format(seed=s)))['players']; G={k:[] for k in d}; A=[]; lines=0; day=0; last=None; HL={k:[] for k in d}
    for l in open(con.format(seed=s),errors='replace'):
        m=re.match(r'\[(\d\d:\d\d:\d\d)\] \[[^\]]*\]:? (?:\(\w+\) )?(\w+) (.*)',l)
        if not m: continue
        t=sec(m[1])
        if last is not None and t<last-43200: day+=86400
        last=t; t+=day; k,r=m[2],m[3]
        q=re.search(r'\(tick (\d+)',r) or re.search(r'replays/world/\w+?-(\d+)',r) or re.search(r' tick (\d+), spell',r)
        if q: A.append((t,int(q[1])))
        if k in G:
            g=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',r)
            if g: G[k].append((t,(int(g[1]),int(g[2]),int(g[3])),g[4]))
            g=re.match(r'leg (made no headway|still without headway).*?: (.*?), (-?\d+), (-?\d+), (-?\d+)',r) or re.match(r'leg (made no headway|still without headway)[^:]*: ([^,]*)',r)
            if g: HL[k].append((t,g[1],g[2],r[:200]))
    A.sort(); ck=[a[0] for a in A]; tk=[a[1] for a in A]; mono=[]
    def clock(tick):
        # nearest anchors by tick
        b=sorted(A,key=lambda a:abs(a[1]-tick))[:2]
        (t1,k1),(t2,k2)=b[0],b[-1]
        return t1+(tick-k1)*((t2-t1)/(k2-k1) if k2!=k1 and abs((t2-t1)/(k2-k1))<.2 else .03)
    for k,p in d.items():
        st=[x for x in L if x['seed']==s and x['player']==k]
        for q in p['stuck']:
            if any(x['start']<=q['tick']<=x['end'] for x in st): continue
            t1=clock(q['tick']); t0=clock(q['tick']-3600); w=[g for g in G[k] if t0-2<=g[0]<=t1+2]; c=collections.Counter()
            for a,b in zip(w,w[1:]+[(t1,None,None)]): c[re.sub(r'-?\d+(, -?\d+)*','N',re.sub(r' \(tried elsewhere.*','',a[2]))]+=max(b[0]-a[0],0)+.05
            rows.append((s,k,q['tick'],(q['x'],q['y'],q['z']),[(x,round(n/sum(c.values()),2)) for x,n in c.most_common(3)]))
        la=p['legLatchedTicks']/1200-sum(x['latchedMinutes'] for x in st)
        if la>1: latch.append((round(la,1),s,k,collections.Counter(h[2].split(',')[0] for h in HL[k] if h[1].startswith('still')).most_common(4)))
for r in sorted(rows,key=lambda r:(r[4][0][0] if r[4] else '')): print(*r[:4],' || '.join(f'{int(n*100)}% {x[:95]}' for x,n in r[4]))
print('LATCHED outside'); [print(' ',*x) for x in sorted(latch,reverse=True)]
