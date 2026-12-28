"""F-25c4hm: a player after logs stands at a log it knows and goes away without cutting any there. python3 -I trees_left.py <folder> [-v REASON]
Prints: every visit by how it ended; those left by what sent it away; how high the logs hang; and the minutes on wood after leaving.
The folder as F-25c4gs-scripts/count.py's. A visit: its goal is about logs and it is within 5 across of a known log, 3 below to 8 above its feet; it ends 8 or more across from
every such log, or at a death. Places: its goal lines, "a log over its head" lines, and the end of a walk to the tree. Known: named by its own lines, not cut by anyone nor forgotten since."""
import gzip,re,glob,json,sys,collections as C
S=sys.argv[1].rstrip('/')+'/'; V=sys.argv[sys.argv.index('-v')+1] if '-v' in sys.argv else None
strip=re.compile(r'^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?')
TICK=re.compile(r'(?:again|thinking) at tick (\d+)')
GOAL=re.compile(r'(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
XYZ=r'(-?\d+), (-?\d+), (-?\d+)'
LOGAT=re.compile(r'(?:Walk to logs at|under the logs at|Mine logs at|Clear the way to logs at|trees \w+ found at|trees seen at) '+XYZ)
WOOD=re.compile(r'\blogs\b|\btrees\b|(?:oak|spruce|birch|jungle|acacia|cherry|mangrove) log')
IRON=re.compile(r"toward iron|for iron|Mine iron|Branch mine|Dig down toward iron")
def I(g): return tuple(int(x) for x in g if x is not None)
def off(lab):
    if re.search(r'night|daylight|[Ss]helter|bed\b|[Ss]leep',lab): return 'night'
    if re.search(r'food|hungry|animals|[Ee]at |rabbit|sheep|cow|pig|chicken|fish',lab): return 'food'
    if re.search(r'fight|outmatched|[Hh]ole|flee|cover from|hurt|heal|[Bb]ack off|creeper|attack',lab): return 'a mob, or hurt'
    if re.search(r'water|lava|drown',lab): return 'water or lava'
    if re.search(r'inventory full|Drop surplus|Pick up|settle',lab): return 'its bag, or a drop'
    if re.search(r'elsewhere|no progress',lab): return 'tried elsewhere'
    if re.search(r'Craft|crafting table|furnace',lab): return 'a craft'
    return 'another step'
visits=[]
for d in ('A','B','e17'):
  for f in sorted(glob.glob(S+d+'/*.gz')):
    g=re.search(r'(\d+)\.gz$',f)[1]; rec=json.load(open(S+d+f'/{g}-eval-result.json')); end=rec['ticksRun']
    L=[strip.sub('',l.rstrip('\n')) for l in gzip.open(f,'rt',errors='replace')]
    tk=[0]*len(L); last=0; pts=[(0,0)]
    for i,l in enumerate(L):
        m=TICK.search(l)
        if m and int(m[1])>=last: last=int(m[1]); pts.append((i,last))
    pts.append((len(L),max(last,min(end,last+20))))
    for (i,a),(j,b) in zip(pts,pts[1:]):
        for k in range(i,j): tk[k]=a+(b-a)*(k-i)/(j-i)
    cut=C.defaultdict(list)
    for i,l in enumerate(L):
        m=re.match(r'(\w+) native_break COMPLETED \[.*?(?:at|clear) '+XYZ,l)
        if m: cut[I(m.groups()[1:])].append((i,m[1]))
    for p in ('Echo','Sol','Kindred'):
        ws=sorted((s['tick']-3600,s['tick']) for s in rec['players'][p]['stuck'])
        known={}; v=None; lab=''; pos=None; iron=False; mk=None; mkt=-9e9; got=[]; died=[]; mine=[]
        def live(k,i): return k in known and not any(known[k]<c<=i for c,_ in cut.get(k,()))
        def shut(i,how):
            v['i1']=i; v['t1']=tk[i]; v['end']=how; v['next']=lab; mine.append(v)
        for i,l in enumerate(L):
            if p not in l[:60]: 
                continue
            t=tk[i]; q=None
            m=re.search(re.escape(p)+r' Prepare makings.*?\(Gather logs for ([^)]*)\) for (\w+)',l)
            if m: mk=(m[1],m[2]); mkt=t
            if l.startswith(p+' died at'):
                died.append(t)
                if v: shut(i,'died'); v=None
                iron=False; mk=None; pos=None; lab=''; continue
            m=GOAL.match(l)
            if m and m[1]==p:
                q=I(m.groups()[1:4]); lab=m[5]
                if IRON.search(lab): iron=True
                for k in LOGAT.finditer(lab): known[I(k.groups())]=i
            m=re.match(re.escape(p)+' at '+XYZ+': a log over its head at '+XYZ,l)
            if m: q=I(m.groups()[:3]); known[I(m.groups()[3:])]=i
            m=re.match(re.escape(p)+r' native_goto COMPLETED \[Walk .*(?:logs|trees).* at '+XYZ,l)
            if m and pos and max(abs(int(m[1])-pos[0]),abs(int(m[3])-pos[2]))<=12: q=(int(m[1]),pos[1],int(m[3]))
            m=re.match(re.escape(p)+r' memory forgotten: LOG at '+XYZ,l)
            if m:
                k=I(m.groups()); known.pop(k,None)
                if v and k in v['logs'] and 'its own' not in l: v['gone'].add(k)
            m=re.match(re.escape(p)+r' native_break COMPLETED \[Mine logs at '+XYZ,l)
            if m:
                got.append(t)
                if v: v['cut']=True
            if re.match(re.escape(p)+r' picked up \d+ minecraft:\w+_(log|wood|stem)\b',l):
                got.append(t)
                if v: v['cut']=True
            if v:
                if re.match(re.escape(p)+r' native_goto BLOCKED: No walkable.*\[Walk .*(logs|trees)',l): v['why'].append('no walk to it')
                if 'refused under cover' in l: v['why'].append('no walk to it, under cover')
                m=re.match(re.escape(p)+r' native_break (BLOCKED|CANCELLED|FAILED): (.*?) \[(?:Mine|Clear the way to) logs',l)
                if m: v['why'].append('its cut: '+m[2][:60])
                if 'F-25c4gs1' in l: v['said'].append(l)
            if q is None: continue
            pos=q
            near=[k for k in list(known) if live(k,i) and max(abs(k[0]-q[0]),abs(k[2]-q[2]))<=5 and -3<=k[1]-q[1]<=8]
            if v:
                if not any(max(abs(k[0]-q[0]),abs(k[2]-q[2]))<8 for k in v['logs']): shut(i,'left'); v=None
                else:
                    v['logs'].update(near); v['ys'].append(q[1]); v['wood']|=bool(WOOD.search(lab)); v['labs'].append(lab)
            if v is None and near and WOOD.search(lab):
                pu=mk if t-mkt<=600 else None
                v=dict(run=d,seed=g,p=p,i0=i,t0=t,at=q,logs=set(near),gone=set(),cut=False,why=[],said=[],ys=[q[1]],labs=[lab],wood=True,
                       gz=bool(iron and pu and pu[0]=='a crafting table' and pu[1] in('shield','iron_chestplate')))
        if v: lab='end'; shut(len(L)-1,'end'); v=None
        for x in mine:
            nx=min([a for a in got if a>x['t1']],default=end); dd=min([a for a in died if a>=x['t1']],default=None)
            x['till']=min(nx,dd if dd is not None else end,end); x['dies']=dd is not None and dd<=nx
            x['stuck']=sum(max(0,min(x['till'],b)-max(x['t1'],a)) for a,b in ws)
            # cut by another, or gone, by the time it left
            alive=[k for k in x['logs'] if k not in x['gone'] and not any(x['i0']<=c<=x['i1'] and who!=p for c,who in cut.get(k,()))]
            x['alive']=alive; x['L']=L; x['tk']=tk
        visits+=mine
# why
stuckline=re.compile(r'its gather found no logs, with \d+ within 8 blocks of '+XYZ+r': .*?; (.*)')
for x in visits:
    if x['cut']: x['res']='cut'; continue
    if not x['alive']: x['res']='gone'; continue
    x['res']='left'
    rule=None
    for i in range(x['i0'],min(len(x['L']),x['i1']+1)):
        m=stuckline.search(x['L'][i])
        if m and any(max(abs(int(m[1])-k[0]),abs(int(m[3])-k[2]))<=8 for k in x['alive']):
            r=C.Counter(re.sub(r'(until|from|after) .*| \d+.*','',re.sub(r'^'+XYZ+' ','',s)).strip().replace(', tree given up','') for s in m[4].split('; ') if re.match(XYZ,s)); rule='said: '+r.most_common(1)[0][0]
    if x['end']=='died': x['why_']='died there'
    elif x['end']=='end': x['why_']="the game's end"
    elif rule: x['why_']=rule
    elif not WOOD.search(x['next']): x['why_']='called off: '+off(x['next'])
    elif min(k[1] for k in x['alive'])>max(x['ys'])+5: x['why_']='every log over 5 above its feet'
    elif x['why']: x['why_']=C.Counter(x['why']).most_common(1)[0][0]
    elif any('Climb toward the surface for logs' in a for a in x['labs']+[x['next']]): x['why_']='climbed, no reason said'
    else: x['why_']='still after logs, no reason said'
print('visits',len(visits),{k:sum(x['res']==k for x in visits) for k in('cut','gone','left')},'players',{k:len({(x['run'],x['seed'],x['p']) for x in visits if x['res']==k}) for k in('cut','gone','left')})
def union(xs):
    by=C.defaultdict(list)
    for x in xs: by[x['run'],x['seed'],x['p']].append((x['t1'],x['till']))
    out={}
    for k,iv in by.items():
        iv.sort(); s=0; e=-1
        for a,b in iv:
            if b>e: s+=b-max(a,e); e=b
        out[k]=s/1200
    return out
def line(n,xs):
    u=union(xs); print(f"{n:44} visits {len(xs):4} players {len(u):3} min till next log {sum(u.values()):7.1f}  3+min players {sum(a>=3 for a in u.values()):3}  on stuck clock {len({(x['run'],x['seed'],x['p']) for x in xs if x['stuck']>0}):3}  died before a log {sum(x['dies'] for x in xs):3}")
le=[x for x in visits if x['res']=='left']; line('all left',le); line("less F-25c4gz's",[x for x in le if not x['gz']])
for k,_ in C.Counter(x['why_'] for x in le).most_common(): line('  '+k,[x for x in le if x['why_']==k])
if V:
    for x in [x for x in le if V in x['why_']][:40]:
        print(x['run'],x['seed'],x['p'],round(x['t0']),'-',round(x['t1']),'at',x['at'],'logs',sorted(x['alive'])[:3],'| next:',x['next'][:80],'| till',round((x['till']-x['t1'])/1200,1),x['why'][:3])

def h(x):
    ks=[k for k in x['logs'] if k not in x['gone']]
    return min(k[1] for k in ks)-min(x['ys']) if ks else None
for x in visits: x['h']=h(x); x['long']=x['till']-x['t1']>=1200
after=lambda x:x['res']=='left' and WOOD.search(x['next']) is not None and x['end']=='left'
af=[x for x in visits if after(x) and x['h'] is not None and x['long']]
def cutbelow(x):
    for i in range(x['i0']):
        m=re.match(r'\w+ native_break COMPLETED \[Mine logs at '+XYZ,x['L'][i])
        if m:
            k=I(m.groups())
            if any(max(abs(k[0]-a[0]),abs(k[2]-a[2]))<=3 and k[1]<a[1] for a in x['alive']): return True
    return False
st=[x for x in af if x['h']>=6 and cutbelow(x)]
own=[x for x in visits if x['res'] in('cut','left')]
print('lowest known log over its lowest feet:   cut | left, still after logs | of them no log within 1,200 ticks')
for lo,hi in ((-9,0),(1,2),(3,3),(4,4),(5,5),(6,6),(7,12)):
    c=[x for x in own if x['h'] is not None and lo<=x['h']<=hi]
    print(f'{lo:3}..{hi:3}', sum(x['res']=='cut' for x in c), sum(bool(after(x)) for x in c), sum(bool(after(x)) and x['long'] for x in c))
def woodmin(xs):
    out=C.Counter()
    seen=C.defaultdict(list)
    for x in xs: seen[x['run'],x['seed'],x['p']].append(x)
    for k,vs in seen.items():
        L=vs[0]['L'];tk=vs[0]['tk'];p=k[2]
        g=[(tk[i],m[5]) for i,l in enumerate(L) if l.startswith(p+' goal at') and (m:=GOAL.match(l))]
        iv=[]; 
        for a,b in sorted((x['t1'],x['till']) for x in vs):
            if iv and a<=iv[-1][1]: iv[-1][1]=max(b,iv[-1][1])
            else: iv.append([a,b])
        for (t,l),(u,_) in zip(g,g[1:]+[(tk[-1],'')]):
            if WOOD.search(l): out[k]+=sum(max(0,min(u,b)-max(t,a)) for a,b in iv)/1200
    return out
for n,xs in (('left, still after logs, no log in 1,200',[x for x in af if not x['gz']]),('6+ up, cut below',[x for x in st if not x['gz']]),('6+ up',[x for x in af if x['h']>=6 and not x['gz']]),('4 or 5 up',[x for x in af if x['h'] in(4,5) and not x['gz']]),('under 4 up',[x for x in af if x['h']<4 and not x['gz']])):
    o=woodmin(xs); line(n,xs); by=C.Counter()
    for k,v in o.items(): by[k[1]]+=v
    print('      with a goal about logs or trees: %.0f min, players with 3+: %d'%(sum(o.values()),sum(v>=3 for v in o.values())),{k:round(v) for k,v in by.most_common()})
