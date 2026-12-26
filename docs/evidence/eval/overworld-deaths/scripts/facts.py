import re,sys,csv
sys.path.insert(0,sys.argv[1]); from sel import sel; from tl import load,THREAT
D=sys.argv[1]
HP=[(re.compile(r'fight starts with \w+: health ([\d.]+)'),1),(re.compile(r'; health ([\d.]+), food \d+'),1),(re.compile(r'unarmed(?: hold)?.* at ([\d.]+) health'),1),(re.compile(r"hold's [\w-]+ at ([\d.]+) health"),1),(re.compile(r'\(health ([\d.]+), food'),1),(re.compile(r'held to fight at ([\d.]+) health'),1),(re.compile(r'fight ends .*?: health ([\d.]+)'),1),(re.compile(r'badly hurt \(([\d.]+) health'),1),(re.compile(r'in the open at ([\d.]+) health'),1),(re.compile(r' ([\d.]+) -> [\d.]+, steps in'),1),(re.compile(r'after it in the open: .*\(health ([\d.]+)\)'),1)]
rows=[]
for f,d in (('main-t72c','t'),('e40c14','e')):
    C={}
    for r,m in sel(D,f):
        s=r['seed']; C.setdefault(s,load(D,d,s)); L,tick=C[s]; p=r['player'];T=int(r['tick'])
        n=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f"(tick {T}," in l)
        own=[(i,L[i]) for i in range(max(0,n-9000),n+1) if re.search(r'\b'+p+r'\b',L[i][:40]) and tick(i)>=T-6000]
        th=[i for i,l in own if THREAT.search(l)]; st=th[-1] if th else n
        for i in reversed(th):
            if tick(st)-tick(i)>300: break
            st=i
        hp=[];ans=[];works=0;mx=0;sees=0;first=None;seq=[]
        for i,l in own:
            for x,_ in HP:
                q=x.search(l)
                if q: hp.append((tick(i)-T,float(q[1])));break
            if i<st: continue
            q=re.search(r'goal at -?\d+ -?\d+ -?\d+: (.*)',l)
            if q:
                g=q[1]
                k='F' if ' Fight ' in g else 'B' if 'Back off' in g or 'Run from' in g else 'C' if 'Take cover' in g else 'H' if 'Hole up' in g else 'N' if 'shelter for the night' in g else 'E' if 'heal before' in g else 'W' if 'Get out of the water' in g else 'w'
                if not seq or seq[-1][0]!=k: seq.append([k,1])
                else: seq[-1][1]+=1
            q=re.search(r'mobs within 8 \{(.*?)\}',l)
            if q: mx=max(mx,sum(map(int,re.findall(r'=(\d+)',q[1]))))
            q=re.search(r'sees \{(.*?)\}',l)
            if q: sees=max(sees,sum(map(int,re.findall(r'=(\d+)',q[1]))))
            if first is None:
                q=re.search(r'fight starts with (\w+).*mobs within 8 (none|\{.*?\})',l)
                if q: first=(q[1],q[2])
        pre=[h for h in hp if h[0]<tick(st)-T]; inn=[h for h in hp if h[0]>=tick(st)-T]
        dl=re.search(r'\(tick \d+, (\w+), ([\w ]+), hunger (\d+), armour (\d+), holding (\w+), (no shield|a shield)',L[n])
        rows.append((f,s,p,T,m,tick(st)-T,pre[-1] if pre else None,inn[0] if inn else None,first,''.join(k for k,_ in seq),mx,sees,dl.groups() if dl else L[n][:200],r['death']))
for x in rows: print('|'.join(map(str,x)))
