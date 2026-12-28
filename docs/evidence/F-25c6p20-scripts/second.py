# F-25c6p20, the lead's read 2: in the thirty games of e40c16 (both arms) and e40c17, fights with a shooter as foe and a
# second mob on the player; blows from that second mob. From the fight recordings (encounters.tar.gz) and the consoles.
# The foe: the target of the fight's strikes ("hit-landed"/"killed target=<id>"), else the nearest mob after the player in
# its first frame. A shooter: a skeleton, stray or pillager, or a piglin whose median distance in the fight was over 3.5 (a
# crossbow piglin keeps its range; the frames carry no weapon). A second mob's blow: "hit-taken from=<type>" of a melee
# type, not the foe's own (for a piglin foe, another piglin within 3 while the foe was beyond 3).
# A death: a console "<name> died at x, y, z" line; its fights: recordings ending within 200 ticks before it, within 12 of
# where it died. "Such blows in its last 200 ticks": second-mob blows in those fights' frames of the 200 ticks before it.
# A fight won: its foe killed, and no death of the player within 200 ticks after.
import re,sys,glob,json,tarfile,math,statistics
SHOOT={'skeleton','stray','pillager'}
MELEE={'zombie','husk','drowned','spider','cave_spider','hoglin','zoglin','piglin','piglin_brute','zombified_piglin','zombie_villager','magma_cube','enderman','wither_skeleton','slime','vindicator','silverfish'}
def fights(d):
    tf=tarfile.open(d+'/encounters.tar.gz'); out=[]
    for m in tf.getmembers():
        if not m.isfile(): continue
        ls=tf.extractfile(m).read().decode().split('\n'); h=json.loads(ls[0]); fr=[json.loads(x) for x in ls[1:] if x.strip()]
        if fr: out.append((h,fr))
    return out
def foe_of(fr):
    for x in fr:
        for e in x['events']:
            m=re.match(r"(?:hit-landed|killed|hit-near|hit-unseen) target=(\w+)",e)
            if m: return m[1]
    s=[s for s in fr[0]['seen'] if s['afterMe']]
    return min(s,key=lambda q:q['distance'])['id'] if s else None
def analyse(fr):
    fid=foe_of(fr)
    if not fid: return None
    types=[s['type'] for x in fr for s in x['seen'] if s['id']==fid]
    if not types: return None
    ftype=types[0]
    dists=[s['distance'] for x in fr for s in x['seen'] if s['id']==fid]
    shooter= ftype in SHOOT or (ftype=='piglin' and statistics.median(dists)>3.5)
    blows=[]
    for x in fr:
        fd=next((s['distance'] for s in x['seen'] if s['id']==fid),None)
        for e in x['events']:
            m=re.match(r"hit-taken from=(\w+)",e)
            if not m or m[1] not in MELEE: continue
            t=m[1]
            if t!=ftype: blows.append(x['tick'])
            elif fd is not None and fd>3 and any(s['type']==t and s['id']!=fid and s['distance']<=3 for s in x['seen']): blows.append(x['tick'])
    killed=any(e==f"killed target={fid}" for x in fr for e in x['events'])
    return dict(ftype=ftype,shooter=shooter,blows=blows,killed=killed,end=fr[-1]['tick'],pos=(fr[-1]['self']['x'],fr[-1]['self']['y'],fr[-1]['self']['z']),start=fr[0]['tick'])
rows=[]; won=[]
for base,label in [('e16a','e40c16 A'),('gz2','e40c16 B'),('e17','e40c17')]:
    for c in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
        d=c.rsplit('/',1)[0]; seed=c.split('/')[-2]
        F=[a for a in (analyse(fr) for h,fr in fights(d)) if a]
        deaths=[]
        for l in open(c,errors='replace'):
            m=re.search(r"\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): \w+ (?:was )?(.*?) \(tick (\d+)",l)
            if m: deaths.append((m[1],(int(m[2]),int(m[3]),int(m[4])),m[5],int(m[6])))
        for name,pos,cause,t in deaths:
            near=[a for a in F if t-200<=a['end']<=t+5 and math.dist(a['pos'],pos)<=12]
            sh=[a for a in near if a['shooter']]
            if not sh: continue
            n=sum(1 for a in sh for b in a['blows'] if t-200<=b<=t)
            rows.append((label,seed,name,t,cause.split(' by ')[-1][:30],'/'.join(sorted({a['ftype'] for a in sh})),n))
        for a in F:
            if a['shooter'] and a['killed'] and not any(t-200<=a['end']<=t and math.dist(a['pos'],p)<=12 for _,p,_,t in deaths):
                won.append((label,seed,a['ftype'],len(a['blows'])))
print("deaths with a shooter fight in their last 200 ticks:",len(rows))
for r in rows: print("  ",r)
print("with 2 or more second-mob blows in their last 200 ticks:",sum(1 for r in rows if r[6]>=2))
print("fights won against a shooter:",len(won),"; with 2 or more second-mob blows:",sum(1 for w in won if w[3]>=2),"; with any:",sum(1 for w in won if w[3]>=1))
