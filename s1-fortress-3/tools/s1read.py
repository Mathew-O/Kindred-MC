"""The fortress stage batch, by world (docs/evidence/eval/s1-fortress-stage/card.md). s1read.py <build folder> [json out]"""
import json,re,sys,math
from pathlib import Path
S=Path('/tmp/claude-0/s/794323434086/scratchpad'); saw={}
for c in S.glob('s1/*/*/console.txt'):
    for l in open(c,errors='replace'):
        m=re.search(r'\]: (\w+) sees a fortress at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: saw[c.parent.name]=(m[1],tuple(map(int,m.groups()[1:]))); break
T=lambda l:sum(int(x)*k for x,k in zip(l[1:9].split(':'),(3600,60,1)))
out={}
for d in sorted(Path(sys.argv[1]).glob('*/e40-seed-*/*-r[12]')):
    seed,r=d.name.rsplit('-r',1); P,B=saw[seed]; run=json.load(open(d/'run.json')); rate=run['ticksASecond']; L=[l for l in open(d/'console.txt',errors='replace') if re.match(r'\[\d\d:',l)]
    t0=None; near=1e9; reach=None; rods=0; home=None; died=None; blaze=None; start=None; inn=True; walks={}; tag=0; dist0=None; hp=None
    for l in L:
        if not re.search(r'\b%s\b'%P,l): continue
        m=re.search(r'\]: %s goal at (-?\d+) (-?\d+) (-?\d+): (.*)'%P,l)
        if m:
            if t0 is None: t0=T(l)
            c=tuple(map(int,m.groups()[:3])); q=math.dist(c,B); dist0=q if dist0 is None else dist0
            if inn and not died: near=min(near,q)
            if inn and not died and q<=8 and reach is None: reach=round((T(l)-t0)*rate); 
            if start is None: start=m[4][:80]
        if t0 is None: t0=T(l) if 'goal' in l else None
        now=0 if t0 is None else round((T(l)-t0)*rate)
        m=re.search(r'health ([\d.]+), food (\d+)',l)
        if m and hp is None: hp=(float(m[1]),int(m[2]),now)
        m=re.search(r'picked up (\d+) minecraft:blaze_rod',l)
        if m and inn and not died: rods+=int(m[1])
        if re.search(r'fight starts with blaze',l) and blaze is None and not died: blaze=now
        if re.search(r'steps through the portal from the_nether',l) and not died and home is None: home=(now,rods); inn=False
        m=re.search(r'died at .*?: \w+ (.*?) \(tick',l)
        if m and died is None: died=(now,m[1],inn)
        if 'F-25c6n8)' in l or 'F-25c6n6)' in l: tag+=1
        m=re.search(r'(COMPLETED|BLOCKED).*\[(Walk along the fortress for blazes|Make a way onto the fortress)',l)
        if m: walks[m[2][:4]+' '+m[1]]=walks.get(m[2][:4]+' '+m[1],0)+1
    # home counts only while the player was in the Nether; a death right after the step on the Nether side is a death
    if home and died and died[0]-home[0]<200 and died[1].startswith('burned'): home=None
    end='home, %d rods'%home[1] if home else 'died '+died[1] if died and died[2] else 'still out' if not died else 'died '+died[1]
    out[d.name]=dict(player=P,reached=reach,startdist=round(dist0) if dist0 is not None else None,nearest=round(near) if near<1e9 else None,rods=rods,home=home,died=died,blaze=blaze,end=end,ticks=run['ticksRun'],jar=run['jarSha256'][:12],start=start,hp=hp,walks=walks,tag=tag)
    print(d.name,P,'| start',out[d.name]['startdist'],'off, hp/food',hp,'|',start,'| reached',reach,'nearest',out[d.name]['nearest'],'| blaze fight',blaze,'rods',rods,'|',end,'at',(home or died or ('-',))[0],'|',walks,tag,'|',out[d.name]['jar'],run['ticksRun'])
if len(sys.argv)>2: json.dump(out,open(sys.argv[2],'w'),indent=1)
W={}
for k,v in out.items(): W.setdefault(k.rsplit('-r',1)[0],[]).append(v)
print(len(W),'worlds; by world of 2: reached',{k:sum(x['reached'] is not None for x in v) for k,v in W.items()}); print('home with rods',{k:sum(bool(x['home'] and x['home'][1]) for x in v) for k,v in W.items()}); so=sum(x['end']=='still out' for v in W.values() for x in v); print('still out',so,'of',len(out))
