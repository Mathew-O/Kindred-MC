"""What each player did between knowing of a fortress and holding a blaze rod, one row a Nether visit.
rod.py <console.txt or .gz>... [--json out]. Reads consoles only. Positions are the goal lines' (the player's own)."""
import sys,re,gzip,json,os
from collections import Counter,OrderedDict
P=r'(Kindred|Echo|Sol)'
T=re.compile(r'\[(\d\d):(\d\d):(\d\d)\]')
def sec(l):
    m=T.search(l[:14]); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
def load(p):
    o=gzip.open(p,'rt',errors='replace') if p.endswith('.gz') else open(p,errors='replace')
    return [l.rstrip('\n') for l in o]
def d3(a,b): return sum((x-y)**2 for x,y in zip(a,b))**.5
def fam(g):
    g=re.sub(r' \(tried elsewhere.*','',g); g=re.sub(r'^End: ','',g)
    g=re.sub(r'^(Blaze rods|Fortress|Nether|Pearls|Prepare): ','',g)
    g=re.sub(r'(Look for blazes about the fortress|Find a Nether fortress for blazes|A blaze in sight: its rod) - ','',g)
    return step(g)
def step(s):
    s=re.sub(r'-?\d+, -?\d+, -?\d+','#',s); s=re.sub(r'\b(north|south|east|west)\b','<way>',s)
    s=re.sub(r':.*','',s) if re.match(r'(Make a way|Cut through|Climb|Explore)',s) else s
    return re.sub(r'\d+','#',s)[:70]
def visits(path):
    L=load(path); seed=re.search(r'-(\d+)-console',os.path.basename(path))[1]
    tick=[None]*len(L); last=None; ticks=[]
    for i,l in enumerate(L):
        m=re.search(r'(?:asked again at tick |died at .*\(tick )(\d+)',l)
        if m and (not ticks or ticks[-1][1]<=int(m[1])<=ticks[-1][1]+6000): ticks.append((i,int(m[1])))
    ks=[k for k,_ in ticks]
    import bisect
    def tk(i):
        j=bisect.bisect_left(ks,i)
        if not ks: return None
        if j==0: return ticks[0][1]
        if j==len(ks): return ticks[-1][1]
        (a,x),(b,y)=ticks[j-1],ticks[j]; return int(x+(y-x)*(i-a)/max(1,b-a))
    open_={}; bricks={}; known={}; out=[]; n=Counter()
    for i,l in enumerate(L):
        m=re.search(P+r' steps through the portal from (\w+): (.*)',l)
        if m:
            w=m[1]
            if m[2]=='overworld':
                if w in open_: open_.pop(w).update(end='came back unlogged, crossed again',endline=i,endtick=tk(i))
                n[w]+=1
                open_[w]=dict(seed=seed,who=w,n=n[w],line=i,tick=tk(i),t=L[i][1:9],food=m[3].split(' (F-')[0],lines=[],end=None,brick0=list(bricks.get(w,[])))
                out.append(open_[w])
            elif w in open_: v=open_.pop(w); v.update(end='back through its portal',endline=i,endtick=tk(i))
            continue
        for w in list(open_):
            if w not in l: continue
            v=open_[w]; v['lines'].append(i)
            m=re.search(w+r' (?:sees a fortress at|fortress at) (-?\d+), (-?\d+), (-?\d+)',l)
            if m:
                b=tuple(map(int,m.groups()))
                if b not in bricks.setdefault(w,[]): bricks[w].append(b)
                v.setdefault('knew',i)
            if 'knew' not in v and re.search(w+r' goal at .*End: Blaze rods',l): v['knew']=i
            m=re.search(w+r' died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+)',l)
            if m: v.update(end='died: '+m[4],endline=i,endtick=int(m[5]),at=tuple(map(int,m.groups()[:3])),dline=l); open_.pop(w)
    for w,v in open_.items(): v.update(end='run ended there',endline=len(L)-1,endtick=tk(len(L)-1))
    for v in out:
        w=v['who']; bs=[b for b in bricks.get(w,[])]
        v['bricks']=bs; seg=[(i,L[i]) for i in v['lines']]; k=v.get('knew')
        pos=[]
        for i,l in seg:
            m=re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
            if m: pos.append((i,tuple(map(int,m.groups()[:3])),m[4]))
        v['pos']=pos; v['near']=v['min']=None
        for i,p,g in pos:
            if bs:
                d=min(d3(p,b) for b in bs)
                if v['min'] is None or d<v['min']: v['min']=d; v['minline']=i
                if d<=24 and v['near'] is None: v['near']=i
        v['adv']=next((i for i,l in seg if 'A Terrible Fortress' in l),None)
        v['along']=sum('Walk along the fortress' in l and 'goal at' in l for _,l in seg)
        v['given']=Counter(); v['ended']=Counter()
        fr=k if k is not None else 10**9
        for i,p,g in pos:
            if i>=fr: v['given'][fam(g)]+=1
        for i,l in seg:
            m=re.search(w+r' native_\w+ (COMPLETED|BLOCKED|CANCELLED|FAILED)(?:: (.*?))? \[(.*)\]',l)
            if m and i>=fr: v['ended'][(step(m[3]),m[1],re.sub(r'-?\d+(\.\d+)?','#',m[2] or '')[:60])]+=1
        v['fights']=[L[i][1:9]+' '+l.split(w+' ',1)[1][:170] for i,l in seg if 'fight starts with blaze' in l]
        v['blazelines']=[(i,l) for i,l in seg if re.search(r"blaze's sight|blaze in sight|fight starts with blaze|from the blaze|held from the blazes|\[Fight blaze\]|Close on the blaze|blaze rod\]|cover from blaze",l,re.I)]
        v['tkf']=tk; v['L']=L
    return out
if __name__=='__main__':
    rows=[]
    for p in sys.argv[1:]: rows+=visits(p)
    knew=0
    print(len(rows),'visits')
    for v in rows:
        k=v.get('knew'); tk=v['tkf']
        if k is None: print(f"{v['seed']:>9} {v['who']:<7}#{v['n']} t{v['tick']} lasted {v['endtick']-v['tick']:>6}  no fortress known                         | {v['end'][:70]}"); continue
        print(f"{v['seed']:>9} {v['who']:<7}#{v['n']} t{v['tick']} lasted {v['endtick']-v['tick']:>6}  knew +{tk(k)-v['tick']}{' (from before)' if v['brick0'] else ''} bricks {v['bricks'][:3]} nearest {v['min'] and round(v['min'])} within24 {'+%d'%(tk(v['near'])-v['tick']) if v['near'] else '-'} adv {'+%d'%(tk(v['adv'])-v['tick']) if v['adv'] else '-'} along {v['along']} blazelines {len(v['blazelines'])} fights {len(v['fights'])} | {v['end'][:70]}")
