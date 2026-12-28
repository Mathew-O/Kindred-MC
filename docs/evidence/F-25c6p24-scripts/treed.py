# F-25c6p24: every treed spell (a wait on a perch out of a hoglin's reach) in e40c16 (both arms) to e40c20.
# Per spell: its length (the "over"/"given up" line's ticks), whether the hoglin below was a baby, piglins in it, and a death
# within 600 ticks of its end. Baby: (1) a kept moment of that player inside the spell: the hoglin nearest under its spot,
# Age < 0; else (2) F-25c6p9's "no blow from above ... the arm's reach false ...; A above, B across" in the spell, where a
# grown hoglin's box (1.4 high, 1.4 wide) would be within the arm's 3.0 from the eyes (1.62): baby; else unknown.
# Piglins: any of the player's lines in the spell naming a piglin (its fights, covers, "sees {...piglin...}", hurt by one).
# Run: python3 treed.py <batch>=<glob of game folders, each holding console.txt and replays/> ...
import re,sys,glob,json,math,collections,os
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
START=re.compile(r"\]: (\w+) treed spell at (-?\d+), (-?\d+), (-?\d+) in the_nether: hoglin ([\d.]+) away \(([\d.]+) across\), (-?[\d.]+) below")
END=re.compile(r"\]: (\w+) treed spell (over|given up) at .* after (\d+) ticks(.*)")
DIED=re.compile(r"\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+),")
NOBLOW=re.compile(r"\]: (\w+) F-25c6p9: no blow from above at .*the arm's reach (true|false), in sight (true|false); ([\d.]+) above, ([\d.]+) across")
HURT=re.compile(r"\]: (\w+) hurt fast: .*?by (.*?); health")
ENT=re.compile(r'pos: \[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\], nbt: \{[^\n]*?(?:Age: (-?\d+),)?[^\n]*id: "minecraft:(hoglin|piglin|piglin_brute)"')
def grown_in_reach(above, across):
    eyes=above+1.62; top=1.4; dy=max(0,eyes-top); dx=max(0,across-0.7)
    return math.hypot(dx,dy)<=3.0
def kept(folder,player,lo,hi):
    out=[]
    for rp in glob.glob(f"{folder}/replays/*/{player}-*/replay.json"):
        t=int(rp.split('-')[-1].split('/')[0])
        if not lo<=t<=hi: continue
        at=json.load(open(rp))['at']; s=open(rp.replace('replay.json','replay.snbt')).read()
        ents=s[s.find('entities: ['):]
        hog=[]
        for line in ents.split('\n'):
            if 'id: "minecraft:hoglin"' not in line: continue
            p=re.search(r'pos: \[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]',line); a=re.search(r'Age: (-?\d+)',line)
            x,y,z=map(float,p.groups()); hog.append((math.hypot(x-at[0],z-at[2]),at[1]-y,int(a[1]) if a else 0))
        hog=[h for h in hog if h[1]>0.5 and h[0]<=8]
        if hog: out.append(min(hog))
    return out
import tarfile
GI={}
def game_index(folder):
    # every hoglin in every kept moment of the game: uuid8 -> [(tick, age, x, y, z)]; and the boxes
    H=collections.defaultdict(list); boxes=[]
    for rp in glob.glob(f"{folder}/replays/*/*/replay.json"):
        j=json.load(open(rp)); t=j['tick']; o=j['origin']; sz=j['size']
        if 'nether' not in j['dimension']: continue
        s=open(rp.replace('replay.json','replay.snbt')).read(); hs=[]
        for line in s[s.find('entities: ['):].split('\n'):
            if 'id: "minecraft:hoglin"' not in line: continue
            u=re.search(r'UUID: \[I; (-?\d+),',line); p=re.search(r'Pos: \[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]',line); a=re.search(r'Age: (-?\d+)',line)
            if not (u and p): continue
            e=(t,int(a[1]) if a else 0,*map(float,p.groups())); H[format(int(u[1])&0xffffffff,'08x')].append(e); hs.append(e)
        boxes.append((t,o,sz,hs))
    return H,boxes
def babyat(entries,t):
    # baby at tick t from any sighting: Age grows by one a tick to 0
    for (tr,age,*_ ) in entries:
        if age<0 and age+(t-tr)<0: return True
        if age==0 and tr<=t: return False
    for (tr,age,*_ ) in entries:
        if age==0 and tr>t and tr-t<1: return False
    return None
def recorded(folder,player,lo,hi):
    try: names={u['name']:u['uuid'] for u in json.load(open(f"{folder}/usercache.json"))}
    except Exception: return []
    uid=names.get(player); ids=[]
    if not uid or not os.path.exists(f"{folder}/encounters.tar.gz"): return []
    with tarfile.open(f"{folder}/encounters.tar.gz") as t:
        for m in t.getmembers():
            if not m.isfile() or uid not in m.name: continue
            for l in t.extractfile(m).read().decode(errors='replace').split('\n')[1:]:
                if not l.startswith('{"tick"'): continue
                f=json.loads(l)
                if lo<=f['tick']<=hi:
                    for x in f['seen']:
                        if x['type']=='hoglin': ids.append(x['id'])
    return ids
GI={}
rows=[]
for arg in sys.argv[1:]:
    batch,pat=arg.split('=',1)
    for folder in sorted(glob.glob(pat)):
        c=f"{folder}/console.txt"
        if not os.path.exists(c): continue
        seed=os.path.basename(folder.rstrip('/')); last={}; open_={}; deaths=[]
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m: last[m[1] or m[3]]=int(m[2] or m[4])
            m=DIED.search(l)
            if m: deaths.append((m[1],int(m[6]),m[5])); last[m[1]]=int(m[6]); continue
            m=START.search(l)
            if m:
                p=m[1]; open_[p]=dict(at=(int(m[2])+0.5,int(m[3]),int(m[4])+0.5),batch=batch,seed=seed,folder=folder,player=p,start=last.get(p,0),across=float(m[6]),below=float(m[7]),piglin=False,noblow=[],hurt=collections.Counter()); continue
            m=END.search(l)
            if m and m[1] in open_:
                r=open_.pop(m[1]); r['ticks']=int(m[3]); r['how']=m[2]; r['end']=last.get(m[1],0); st=re.search(r'(\d+) strike',m[4]); r['strikes']=int(st[1]) if st else None; r['told_reach']='in strike reach' in m[4]; r['armed']='armed yes' in m[4]; rows.append(r); continue
            for p,r in open_.items():
                if f"]: {p} " in l[:80] or f": {p} " in l[:90]:
                    if 'piglin' in l and 'zombified_piglin' not in l.replace('piglin=','') or re.search(r'\bpiglin(_brute)?\b',l.replace('zombified_piglin','')): r['piglin']=True
                    n=NOBLOW.search(l)
                    if n: r['noblow'].append((n[2]=='true',float(n[4]),float(n[5])))
                    h=HURT.search(l)
                    if h:
                        for src in h[2].split(', '): r['hurt'][src.rsplit(' ',1)[0]]+=1
        for p,r in open_.items(): r['ticks']=last.get(p,0)-r['start']; r['how']='game end'; r['end']=last.get(p,0); rows.append(r)
        for r in rows:
            if r['folder']!=folder: continue
            d=next(((t,c) for pp,t,c in deaths if pp==r['player'] and r['start']<=t<=r['end']+600),None)
            r['death']=d
            if folder not in GI: GI[folder]=game_index(folder)
            H,boxes=GI[folder]
            px,py,pz=r['at']; seen=[]
            for (t,o,sz,hs) in boxes:
                if r['start']<=t<=r['end'] and o[0]<=px<o[0]+sz[0] and o[2]<=pz<o[2]+sz[2]:
                    under=[(math.hypot(h[2]-px,h[4]-pz),h) for h in hs if py-h[3]>0.5 and math.hypot(h[2]-px,h[4]-pz)<=8]
                    if under: seen.append(min(under)[1])
            ids=recorded(folder,r['player'],r['start'],r['end'])
            rb=[babyat(H[i],r['start']) for i in set(ids) if H.get(i)]
            if seen: r['baby']='baby' if seen[0][1]<0 else 'grown'; r['by']='kept'
            elif any(x is True for x in rb): r['baby']='baby'; r['by']='recorded'
            elif rb and all(x is False for x in rb): r['baby']='grown'; r['by']='recorded'
            elif any((not reach) and grown_in_reach(a,b) for reach,a,b in r['noblow']): r['baby']='baby'; r['by']='reach'
            elif r['noblow']: r['baby']='grown'; r['by']='reach'
            else: r['baby']='unknown'; r['by']=''
json.dump([{k:(v if k!='hurt' else dict(v)) for k,v in r.items() if k!='folder'} for r in rows],open('treed.json','w'),indent=0,default=str)
T=collections.defaultdict(lambda:[0,0,0])
for r in rows:
    k=(r['batch'],r['baby']); T[k][0]+=1; T[k][1]+=r['ticks']; T[k][2]+=bool(r['death'])
for k,v in sorted(T.items()): print(k,'spells',v[0],'minutes',round(v[1]/1200,1),'deaths within 600',v[2])
print('all spells',len(rows),'minutes',round(sum(r['ticks'] for r in rows)/1200,1))
