"""F-25c4gs, counted again (2026-12-27): climbing for logs under the ground past a log it knows at its own level.
Run: python3 -I count.py <folder> [cut] [-v]. The folder holds one folder a run, A (52068583141), B (52070287297) and e17 (52113845892),
each with <seed>.gz (the console) and <seed>-eval-result.json.
- An episode: from the first "Climb toward the surface for logs" within 32 blocks of a known log at most 6 above or below it, until it has a
  log, dies or the game ends; kept if it went 3 or more up. Known: named by its own goal lines, and since then neither cut by anyone nor
  forgotten by it ("cut" keeps those, as the first count did).
- Clock: "asked again at tick N" and "thinking at tick N" only; other ticks in the console can be ones to come.
- Stuck: the record's 3,600 ticks before each spell's tick, and the latched spans.
- F-25c4gz's: a crafting table for the shield or the chestplate, after the life's first step toward iron. All of them are taken off."""
import gzip,re,glob,json,sys,collections as C
S=sys.argv[1].rstrip('/')+'/'
V='-v' in sys.argv; KEEPCUT='cut' in sys.argv
sec=re.compile(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?')
TICK=re.compile(r'(?:again|thinking) at tick (\d+)')
GOAL=re.compile(r'(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
LOGAT=re.compile(r'(?:Walk to logs at|under the logs at|Mine logs at|Clear the way to logs at|trees \w+ found at|trees seen at) (-?\d+), (-?\d+), (-?\d+)')
CL='Climb toward the surface for logs'
IRON=re.compile(r"toward iron|for iron|Mine iron|Branch mine|Dig down toward iron")
def purpose(mk,why,iron):
    if mk:
        w,f=mk
        p='table for '+f if w=='a crafting table' else w+' for '+f
    else: p=re.sub(r' \(tried.*','',why)
    gz=bool(iron and mk and mk[0]=='a crafting table' and mk[1] in('shield','iron_chestplate')) or bool(iron and not mk and re.search('chestplate|shield',why))
    return p,gz
def overlap(a,b,ws): return sum(max(0,min(b,y)-max(a,x)) for x,y in ws)
eps=[]
for d,name in (('A','A'),('B','B'),('e17','e17')):
  for f in sorted(glob.glob(S+d+'/*.gz')):
    g=re.search(r'(?:batch-)?(\d+)(?:-console\.txt)?\.gz$',f)[1]
    rec=json.load(open(S+d.split('/')[0]+f'/{g}-eval-result.json')); end=rec['ticksRun']
    L=[sec.sub('',l.rstrip('\n')) for l in gzip.open(f,'rt',errors='replace')]
    tk=[None]*len(L); last=0
    pts=[(0,0)]
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m and int(m[1])>=last: last=int(m[1]); pts.append((i,last))
    pts.append((len(L),max(last,min(end,last+20))))
    for (i,a),(j,b) in zip(pts,pts[1:]):
        for k in range(i,j): tk[k]=a+(b-a)*(k-i)/(j-i)
    cut=C.defaultdict(list)
    for i,l in enumerate(L):
        m=re.match(r'\w+ native_break COMPLETED \[.*? at (-?\d+), (-?\d+), (-?\d+)|\w+ native_break COMPLETED \[.*clear (-?\d+), (-?\d+), (-?\d+)|\w+ memory forgotten: LOG at (-?\d+), (-?\d+), (-?\d+), its own break',l)
        if m: cut[tuple(int(x) for x in m.groups() if x)].append(i)
    for p in ('Echo','Sol','Kindred'):
        r=rec['players'][p]; ws=[(s['tick']-3600,s['tick']) for s in r['stuck']]
        own=[i for i,l in enumerate(L) if l.startswith(p+' ') or p+' Prepare makings' in l or '('+p+': ' in l or l.startswith('F-') and p+' ' in l]
        st=[i for i in own if ' leg made no headway: ' in L[i]]; still=[tk[i] for i in own if ' leg still without headway ' in L[i]]
        stop=[tk[i] for i in own if L[i].startswith(p+' died at') or ' steps through the portal' in L[i]]
        for n,i in enumerate(st):
            t=tk[i]; e=min([x for x in ([tk[st[n+1]]] if n+1<len(st) else [])+stop+[end] if x>t],default=t)
            if not any(t<x<=e for x in still): e=min(e,t+3600)
            ws.append((t,e))
        ws.sort(); mg=[]
        for a,b in ws:
            if mg and a<=mg[-1][1]: mg[-1][1]=max(b,mg[-1][1])
            else: mg.append([a,b])
        ws=mg
        known={}; ep=None; iron=False; mk=None; mkt=-9e9; prev=None
        for i in own:
            l=L[i]; t=tk[i]
            m=re.search(re.escape(p)+r' Prepare makings.*?\(Gather logs for ([^)]*)\) for (\w+)',l)
            if m: mk=(m[1],m[2]); mkt=t
            m=GOAL.match(l)
            if m and m[1]==p:
                q=(int(m[2]),int(m[3]),int(m[4])); lab=m[5]
                if prev and ep:
                    a,plab=prev; dt=t-a
                    ep['all']+=dt
                    if re.search(r'\blogs\b|trees',plab): ep['logs']+=dt
                    if CL in plab:
                        ep['climb']+=dt; ep['stuck']+=overlap(a,t,ws)
                        pu,gz=purpose(mk if t-mkt<=600 else None,plab.split(' - ')[0],iron); ep['pur'][pu]+=dt; ep['gz']+=dt*gz
                prev=(t,lab)
                if IRON.search(lab): iron=True
                for k in LOGAT.finditer(lab): known[tuple(map(int,k.groups()))]=(t,i)
                if CL in lab:
                    near=[(((k[0]-q[0])**2+(k[1]-q[1])**2+(k[2]-q[2])**2)**.5,k) for k in known if abs(k[1]-q[1])<=6]
                    near=[x for x in near if x[0]<=32 and (KEEPCUT or not any(known[x[1]][1]<c<=i for c in cut.get(x[1],())))]
                    if ep is None and near:
                        n=min(near); ep=dict(run=name,seed=g,p=p,t0=t,at=q,log=n[1],off=n[0],top=q[1],all=0,logs=0,climb=0,stuck=0,gz=0,pur=C.Counter())
                    elif ep: ep['top']=max(ep['top'],q[1])
                continue
            m=re.match(re.escape(p)+r' memory forgotten: LOG at (-?\d+), (-?\d+), (-?\d+)',l)
            if m and not KEEPCUT: known.pop(tuple(map(int,m.groups())),None); continue
            m=re.match(re.escape(p)+r' native_break COMPLETED \[Mine logs at (-?\d+), (-?\d+), (-?\d+)',l)
            if m and not KEEPCUT: known.pop(tuple(map(int,m.groups())),None)
            died=l.startswith(p+' died at')
            if ep and (died or m or re.match(re.escape(p)+r' picked up \d+ minecraft:\w+_(log|wood|stem)\b',l)):
                ep['how']='died' if died else 'log'; ep['t1']=t; eps.append(ep); ep=None
            if died: iron=False; mk=None; prev=None
        if ep: ep['how']='end'; ep['t1']=end; eps.append(ep)
eps=[e for e in eps if e['top']>=e['at'][1]+3]
def rep(title,es,k=lambda e:e['climb']):
    by=C.defaultdict(float)
    for e in es: by[e['run'],e['seed'],e['p']]+=k(e)/1200
    print(f"{title}: episodes {len(es)}, players {len(by)}, with 3 min or more {sum(v>=3 for v in by.values())}; minutes {sum(by.values()):.1f}")
    return by
past=lambda e:e['top']-e['log'][1]
across=lambda e:((e['log'][0]-e['at'][0])**2+(e['log'][2]-e['at'][2])**2)**.5
print('all time',end=' ');rep('',eps,lambda e:e['all']); print('goal about logs',end=' ');rep('',eps,lambda e:e['logs'])
rep('in the climb',eps); rep('  of it stuck',eps,lambda e:e['stuck']); rep('  of it gz\'s',eps,lambda e:e['gz']); rep('  less gz\'s',eps,lambda e:e['climb']-e['gz'])
for n in (6,12):
    es=[e for e in eps if past(e)>=n]
    rep(f'{n} or more past the tree: in the climb',es); rep('   stuck',es,lambda e:e['stuck']); rep("   less gz's",es,lambda e:e['climb']-e['gz'])
print('--- the tree 6 or more across, and no farther across than the climb went up')
es=[e for e in eps if 6<=across(e)<=e['top']-e['at'][1]]
rep('in the climb',es); rep('   stuck',es,lambda e:e['stuck']); by=rep("   less gz's",es,lambda e:e['climb']-e['gz'])
print({' '.join(k):round(v,1) for k,v in sorted(by.items(),key=lambda x:-x[1])})
rep("   less gz's, 16 across at most",[e for e in es if across(e)<=16],lambda e:e['climb']-e['gz'])
for r in ('A','B','e17'): rep('   '+r+" less gz's",[e for e in es if e['run']==r],lambda e:e['climb']-e['gz'])
print('--- and those under 6 across, as they stand'); near=[e for e in eps if across(e)<6]
rep('in the climb',near); rep("   less gz's",near,lambda e:e['climb']-e['gz'])
pu=C.Counter()
for e in es: pu.update(e['pur'])
print({k:round(v/1200,1) for k,v in pu.most_common(12)})
if V:
    for e in sorted(es+[x for x in near if x['climb']>=2400],key=lambda e:-e['climb']): print(e['run'],e['seed'],e['p'],round(e['t0']),'at',e['at'],'log',e['log'],f"{across(e):.0f} across, up to {e['top']}, {past(e)} past, {e['how']} after {(e['t1']-e['t0'])/1200:.1f} min; climb {e['climb']/1200:.1f}, stuck {e['stuck']/1200:.1f}, gz {e['gz']/1200:.1f}",dict((k,round(v/1200,1)) for k,v in e['pur'].most_common(2)))
