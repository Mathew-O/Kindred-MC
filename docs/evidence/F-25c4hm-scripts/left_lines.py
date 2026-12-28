"""F-25c4hm1: the minutes on wood that go by after a tree is left uncut, by the rule its line names. python3 -I left_lines.py [-v] <folder>...
A folder: <seed> in every name, *console.txt.gz and *-eval-result.json. From a line's tick to the player's next log, death or the game's end, only while its goal is about
logs or trees. Rule of a line: the commonest of the rules of its nearest three logs, the nearest's on a tie. With more than one line before the next log each minute goes to
the latest one's rule; "in force" gives it to every rule named since the last log, so those shares add up to more than all.
"No night": less what its goal calls waiting for daylight or for the night. "Near": of those, begun within 48 across of the tree that was left. "Climb": of the near ones, its
climbs for the surface, which no rule of the gather sends it on. A step counts by where it began."""
import gzip,re,glob,json,sys,collections as C
strip=re.compile(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?')
TICK=re.compile(r'(?:again|thinking) at tick (\d+)|\(tick (\d+)\)$')
WOOD=re.compile(r'\blogs\b|\btrees\b|(?:oak|spruce|birch|jungle|acacia|cherry|mangrove) log')
XYZ=r'-?\d+, -?\d+, -?\d+'
def kind(r):
    for k,n in (('above its trunk reach','out of reach: over 5 above its feet'),('no trunk foot','out of reach: no ground within 5 under it'),('held until','held till it is up (F-25c4cr3)'),
                ('stranded','stranded, no walk offered'),('unreachable','tried: no way to it, or its cut failed'),('set aside','tried: no way to it, or its cut failed'),('no longer a log','gone: no longer a log'),
                ('usable','none, usable')):
        if r.startswith(k): return n
    return 'other: '+re.sub(r' \d.*','',r)
def read(folder):
    out=[]
    for f in sorted(glob.glob(folder.rstrip('/')+'/*console.txt.gz')):
        g=re.search(r'(\d+)-console',f)[1]; rec=json.load(open(glob.glob(folder.rstrip('/')+f'/{g}-eval-result.json')[0])); end=rec['ticksRun']
        L=[strip.sub('',l.rstrip('\n')) for l in gzip.open(f,'rt',errors='replace')]
        pts=[(0,0)]; last=0
        for i,l in enumerate(L):
            m=TICK.search(l)
            if m and last<=int(m[1] or m[2])<=end+200: last=int(m[1] or m[2]); pts.append((i,last))
        pts.append((len(L),max(last,min(end,last+20)))); tk=[0]*len(L)
        for (i,a),(j,b) in zip(pts,pts[1:]):
            for k in range(i,j): tk[k]=a+(b-a)*(k-i)/(j-i)
        for p in ('Echo','Sol','Kindred'):
            goals=[];stop=[];lines=[]
            for i,l in enumerate(L):
                if l.startswith(p+' goal at '): goals.append((tk[i],l.split(': ',1)[1],tuple(map(int,re.findall(r'-?\d+',l[len(p)+9:].split(':')[0])))))
                elif l.startswith(p+' died at'): stop.append((tk[i],'died')); goals.append((tk[i],'',None))
                elif re.match(p+r' native_break COMPLETED \[Mine logs at |'+p+r' picked up \d+ minecraft:\w+_(log|wood|stem)\b',l): stop.append((tk[i],'log'))
                elif l.startswith('F-25c4hm1: '+p+' at '):
                    rs=[re.sub('^'+XYZ+' ','',x).replace(', tree given up','') for x in re.search(r'nearest: (.*?); blocks in its bag',l)[1].split('; ')]
                    ks=[kind(r) for r in rs]; c=C.Counter(ks); top=max(c.values())
                    tree=[int(v) for v in re.search(r'nearest: (-?\d+), (-?\d+), (-?\d+)',l).groups()]
                    lines.append(dict(tree=tree,known=int(re.search(r'(\d+) log\(s\) known',l)[1]),t=int(re.search(r'\(tick (\d+)\)$',l)[1]),k=next(k for k in ks if c[k]==top),ks=ks,crown='no trunk under it' in l,up=int(re.search(r'the lowest (-?\d+) over',l)[1]),blocks=int(re.search(r'blocks in its bag (\d+)',l)[1]),l=l))
            goals.append((end,'',None))
            def wood(a,b,ask=lambda g_,q:True): return sum(max(0,min(u,b)-max(t,a)) for (t,g_,q),(u,_,_) in zip(goals,goals[1:]) if WOOD.search(g_) and ask(g_,q))/1200
            total=wood(0,end)
            for n,x in enumerate(lines):
                t1,how=min([s for s in stop if s[0]>x['t']],default=(end,'end'))
                nxt=min([y['t'] for y in lines[n+1:]]+[t1]); before=[y for y in lines[:n] if not any(y['t']<s<=x['t'] for s,_ in stop)]
                z=min(nxt,t1); tr=x['tree']; day=lambda g_,q:not re.search(r'daylight|for the night',g_); near=lambda g_,q:day(g_,q) and q and max(abs(q[0]-tr[0]),abs(q[2]-tr[2]))<=48
                x.update(day=wood(x['t'],z,day),near=wood(x['t'],z,near),climb=wood(x['t'],z,lambda g_,q:near(g_,q) and 'Climb toward the surface' in g_))
                x.update(seed=g,p=p,till=t1,how=how,latest=wood(x['t'],min(nxt,t1)),spell=wood(x['t'],t1),inforce={y['k'] for y in before}|{x['k']})
            out.append((g,p,total,lines))
    return out
def tell(name,R):
    al=[x for *_,ls in R for x in ls]; tot=sum(x['latest'] for x in al)
    print(f"\n== {name}: {len(R)} players, {len(al)} lines by {sum(bool(ls) for *_,ls in R)}; on wood in all {sum(r[2] for r in R):.0f} min, after a tree left with a line {tot:.0f}")
    print(f"{'rule':46} lines players |  min  share | in force share | no night | near | climb | games with 5+ min")
    for k in sorted({x['k'] for x in al},key=lambda k:-sum(x['latest'] for x in al if x['k']==k)):
        xs=[x for x in al if x['k']==k]; m=sum(x['latest'] for x in xs); f=sum(x['latest'] for x in al if k in x['inforce']); by=C.Counter()
        for x in xs: by[x['seed']]+=x['latest']
        print(f"{k:46} {len(xs):5} {len({(x['seed'],x['p']) for x in xs}):7} | {m:5.1f}  {100*m/tot:3.0f}% | {f:5.1f}  {100*f/tot:3.0f}% | {sum(x['day'] for x in xs):8.1f} | {sum(x['near'] for x in xs):4.1f} | {sum(x['climb'] for x in xs):5.1f} | {sum(v>=5 for v in by.values())}: "+', '.join(f'{s} {v:.0f}' for s,v in by.most_common() if v>=1))
    print(f"{'all':46} {len(al):5} {len({(x['seed'],x['p']) for x in al}):7} | {tot:5.1f}  100% |              | {sum(x['day'] for x in al):8.1f} | {sum(x['near'] for x in al):4.1f} | {sum(x['climb'] for x in al):5.1f} |")
    nb=C.Counter(); nk=C.Counter()
    for x in al: nb[x['seed']]+=x['near']-x['climb']; nk[x['k']]+=x['near']-x['climb']
    print('  near, no climb: by game',', '.join(f'{s} {v:.1f}' for s,v in nb.most_common()),'| by rule',', '.join(f'{k} {v:.1f}' for k,v in nk.most_common(4)))
    R2=[x for x in al if x['k'].startswith('out of reach')]; m=sum(x['latest'] for x in R2); by=C.Counter(); bp=C.Counter()
    for x in R2: by[x['seed']]+=x['latest']; bp[x['seed'],x['p']]+=x['latest']
    print(f"both 'out of reach' together: {m:.1f} min, {100*m/tot:.0f}%, games with 5+ {sum(v>=5 for v in by.values())}; crowns (nothing under the lowest) {sum(x['crown'] for x in R2)} of {len(R2)} lines, {sum(x['latest'] for x in R2 if x['crown']):.0f} min; two blocks or more in the bag {sum(x['blocks']>=2 for x in R2)}, {sum(x['latest'] for x in R2 if x['blocks']>=2):.0f} min")
    # The most a mend for hanging crowns could give: all that follows a crown left, as if its logs had ended the dry spell.
    cr=[x for x in R2 if x['crown']]; b2=[x for x in cr if x['blocks']>=2]; b3=[x for x in cr if x['known']>=3]; c1=C.Counter()
    for x in cr: c1[x['seed']]+=x['latest']
    print(f"  crowns, the most to be had: {sum(x['latest'] for x in cr):.0f} min; with two blocks in the bag {sum(x['latest'] for x in b2):.0f}; with three logs known or more {sum(x['latest'] for x in b3):.0f}; games with 5+: "+', '.join(f'{s} {v:.0f}' for s,v in c1.most_common() if v>=5))
    print('  by player, 3 min or more:',', '.join(f'{s} {p} {v:.0f}' for (s,p),v in bp.most_common() if v>=3))
    a=C.Counter()
    for x in al: a[x['seed']]+=x['latest']
    print('  all rules by game:',', '.join(f'{s} {v:.0f}' for s,v in a.most_common()))
    print('  it ended by:',dict(C.Counter(x['how'] for x in al)))
if __name__=='__main__':
    V='-v' in sys.argv
    for d in [a for a in sys.argv[1:] if a!='-v']:
        R=read(d); tell(d.rstrip('/').split('/')[-1],R)
        if V:
            for x in sorted((x for *_,ls in R for x in ls),key=lambda x:-x['latest'])[:30]: print(f"{x['latest']:5.1f} day {x['day']:.1f} near {x['near']:.1f} climb {x['climb']:.1f} {x['seed']} {x['p']} {x['t']}-{x['till']:.0f} {x['how']} up {x['up']} bag {x['blocks']} {x['k']} | {x['l'][11:260]}")
