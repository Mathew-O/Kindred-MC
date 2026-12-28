"""Where F-25c4hr's outline would act in forty consoles, and what main did next.
A run: steps within 5 blocks, of three kinds at most, by turns, nothing gained since its first. It acts at the first step at which the run has
20 steps and 600 ticks. Once in 1,200 ticks."""
import pickle,re,collections,math,sys,json
import os
D=os.environ.get('EVENTS','events')+'/'
GOAL=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
PICK=re.compile(r'^(\w+) picked up (\d+) minecraft:(\w+)')
DUG=re.compile(r'^(cobblestone|cobbled_deepslate|dirt|gravel|sand|red_sand|sandstone|granite|diorite|andesite|tuff|calcite|clay_ball|netherrack|basalt|blackstone|soul_s\w+|flint|mossy_cobblestone|\w*terracotta|magma_block|snowball|rotten_flesh|crafting_table|furnace|kelp|\w*coral\w*|seagrass|\w*seeds|\w*_sapling|stick|gold_nugget|raw_copper|torch|moss_block|clay|mud|smooth_basalt|end_stone|\w+_boat|glow_ink_sac|ink_sac|ladder|bone|string)$')
GAIN=re.compile(r'^(\w+) native_(craft|smelt\w*|consume|eat|cast|trade|enchant|bed\w*|sleep\w*) COMPLETED')
# Steps that belong together, or are a purpose of their own: not one of a pair that undoes itself.
OWN=re.compile(r'[Bb]ranch mine|[Cc]ut through|[Ff]ish|[Ww]ait|: clear|clear$|clear #|let what|settle|Pick up|furnace|Drop surplus|bsidian|fill a bucket|Explore the cave|[Ff]lint|gravel|[Cc]ast|[Pp]lace a|torch|Craft|craft|[Ss]melt|Rest|[Ss]leep|bed\b|Dig in|[Ss]eal|Eat|eat |Fight|fight|Hunt|hunt|Approach|Strike|Back off|Run from|Take cover|Hole up|Hold|Close in|Retreat|shield|recover|armou?r|Ready|Mine |chest|store|Starting|Trade|Give|spawner|blaze|Beat')
def kind(g):
    a=re.sub(r' \(tried elsewhere.*?\)','',g); a=re.sub(r'^End: ','',a).split(' - ')[-1]
    a=re.sub(r'-?\d+, -?\d+, -?\d+','#',a); a=re.sub(r'\b(north|south|east|west)\b','WAY',a); return re.sub(r'\b\d+\b','N',a).strip()[:80]
def players(ev,r):
    P={p:dict(g=[],gain=[],mv=[],die=[]) for p in r['players']}
    for t,x in ev:
        m=GOAL.match(x)
        if m:
            if m[1] in P: P[m[1]]['g'].append((t,(int(m[2]),int(m[3]),int(m[4])),kind(m[5]),m[5]))
            continue
        m=PICK.match(x)
        if m:
            if m[1] in P and not DUG.match(m[3]): P[m[1]]['gain'].append((t,m[3]))
            continue
        m=GAIN.match(x)
        if m and m[1] in P: P[m[1]]['gain'].append((t,m[2])); continue
        m=re.search(r'F-25c4fp: (\w+) has had no step',x)
        if m and m[1] in P: P[m[1]]['mv'].append((t,'fp'))
    for p,q in r['players'].items():
        if p in P:
            P[p]['mv']+=[(s['tick'],'dog') for s in q['stuck']]; P[p]['mv'].sort()
            P[p]['die']=[d['tick'] if isinstance(d,dict) else d for d in q['deaths']]; P[p]['gain']+=[(t,'stage '+k) for k,t in q['stages'].items()]; P[p]['gain'].sort()
    return P
def near(a,lo,hi,by): return all(l-by<=x<=h+by for x,l,h in zip(a,lo,hi))
def runs(G,gain,box=5,kinds=3,least=20,long=600,rest=1200):
    """(tick it acts, first tick, kinds, lo, hi, steps, index)"""
    out=[];i=0;quiet=-1;n=len(G);gt=[t for t,_ in gain]
    from bisect import bisect_right
    while i<n:
        lo=list(G[i][1]);hi=list(G[i][1]);K=collections.Counter();turn=0;prev=None;j=i;hit=None
        while j<n:
            t,q,k,_=G[j]
            if j>i and bisect_right(gt,t)>bisect_right(gt,G[i][0]): break
            if t-G[i][0]>6000: break
            if k not in K and len(K)>=kinds and not k.startswith('Drop surplus'): break
            l=[min(a,b) for a,b in zip(lo,q)];h=[max(a,b) for a,b in zip(hi,q)]
            if max(b-a for a,b in zip(l,h))>box: break
            lo,hi=l,h
            if not k.startswith('Drop surplus'):
                K[k]+=1; turn+=k!=prev; prev=k
            m=sum(K.values())
            if m>=least and t-G[i][0]>=long and turn>=m-1-m//10 and sum(1 for a,c in K.items() if c>=3 and not OWN.search(a))>=2:
                hit=(t,G[i][0],dict(K),lo,hi,m,j);break
            j+=1
        if hit and hit[0]>=quiet:
            out.append(hit);quiet=hit[0]+rest;i=hit[6]+1
        else: i+=1
    return out
def after(P,h,by=5,within=1200):
    """How main got out: ticks until it is out of the box and not back in it for 1,200 ticks; and what ended it."""
    t0=h[0];G=[g for g in P['g'] if g[0]>=t0 and g[0]<=t0+12000]; out=None
    for t,q,k,_ in G:
        if not near(q,h[3],h[4],by): out=t if out is None else out
        else: out=None
        if out is not None and t-out>=1200: break
    e=out if out is not None else t0+12000
    mv=[w for t,w in P['mv'] if t0<=t<=e]; die=any(t0<=t<=e for t in P['die']); g=[(t,w) for t,w in P['gain'] if t0<t<=t0+within]
    return (e-t0 if out is not None else None),(mv[0] if mv else None),die,g[:2]
