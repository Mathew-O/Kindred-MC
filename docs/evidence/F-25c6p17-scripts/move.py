# F-25c6p17, the lead's question 1: in the six's "close in" frames, how far the player moved a tick (still < 0.01, slow up to
# 0.06, mid, full >= 0.15) and in how many the shield was up; the piglin's own moves a tick, and whether it drew off as the
# player came. Positions: the frame's own x/z; the piglin's from the player's plus its dx/dz while it is seen.
import json,glob,tarfile,math,sys
fights=[('gz2','8675309','1a247908',41883,'c16B 8675309 Sol'),('e17','8675309','bf3ac468',133482,'c17 8675309 Kindred'),('e16a','202','1a3808dc',287091,'c16A 202 Sol'),('gz2','20261030','258e3833',179954,'c16B 20261030 Kindred'),('e17','707','aeac799a',198107,'c17 707 Kindred'),('gz2','505','b3677b08',138393,'c16B 505 Echo')]
def frames(base,seed,who,start):
    d=glob.glob(f"{base}/e40-seed-{seed}-1/*/console.txt")[0].rsplit('/',1)[0]
    tf=tarfile.open(f"{d}/encounters.tar.gz")
    for mem in tf.getmembers():
        if mem.isfile() and mem.name.startswith(who):
            lines=tf.extractfile(mem).read().decode().split('\n'); h=json.loads(lines[0])
            if h['start']==start: return [json.loads(x) for x in lines[1:] if x.strip()]
tot={}
for base,seed,who,start,label in fights:
    fr=frames(base,seed,who,start)
    sh={k:[0,0] for k in ('still','slow','mid','full')}; pg={'nearer':0,'same':0,'farther':0,'unseen':0}; pm=[]
    for a,b in zip(fr,fr[1:]):
        if b['decision'] not in ('close in','close in out of sight'): continue
        v=math.hypot(b['self']['x']-a['self']['x'],b['self']['z']-a['self']['z'])
        k='still' if v<0.01 else 'slow' if v<=0.06 else 'full' if v>=0.15 else 'mid'
        sh[k][0]+=1; sh[k][1]+=1 if a['self'].get('blocking') else 0
        def pig(x):
            s=[s for s in x['seen'] if s['type']=='piglin' and s['afterMe'] and s.get('dx') is not None]
            if not s: return None
            s=min(s,key=lambda q:q['distance']); return (x['self']['x']+s['dx'],x['self']['z']+s['dz'],s['distance'])
        pa,pb=pig(a),pig(b)
        if pa is None or pb is None: pg['unseen']+=1; continue
        pm.append(math.hypot(pb[0]-pa[0],pb[1]-pa[1]))
        dd=pb[2]-pa[2]
        pg['nearer' if dd<-0.02 else 'farther' if dd>0.02 else 'same']+=1
    n=sum(v[0] for v in sh.values())
    pst=sum(1 for v in pm if v<0.01); pmed=sorted(pm)[len(pm)//2] if pm else 0
    print(f"{label}: {n} close-in ticks; player still {sh['still'][0]} (shield up {sh['still'][1]}), slow {sh['slow'][0]} ({sh['slow'][1]}), mid {sh['mid'][0]} ({sh['mid'][1]}), full {sh['full'][0]} ({sh['full'][1]}) | piglin: moved median {pmed:.3f}/tick, still in {pst} of {len(pm)}; the gap nearer {pg['nearer']}, same {pg['same']}, farther {pg['farther']}, unseen {pg['unseen']}")
    for k,v in sh.items(): tot.setdefault(k,[0,0]); tot[k][0]+=v[0]; tot[k][1]+=v[1]
print("all six:",tot)

# What opens the gap again: per close-in tick, the gap's change split into the player's own part and the piglin's part,
# and the hits (knockback) among the ticks the player moved away.
print()
for base,seed,who,start,label in fights:
    fr=frames(base,seed,who,start)
    closedP=openedP=closedG=openedG=0.0; kb=0; kbopen=0.0
    def pig(x):
        s=[s for s in x['seen'] if s['type']=='piglin' and s['afterMe'] and s.get('dx') is not None]
        if not s: return None
        s=min(s,key=lambda q:q['distance']); return (x['self']['x']+s['dx'],x['self']['z']+s['dz'])
    for a,b in zip(fr,fr[1:]):
        if b['decision'] not in ('close in','close in out of sight'): continue
        pa,pb=pig(a),pig(b)
        if pa is None or pb is None: continue
        A=(a['self']['x'],a['self']['z']); B=(b['self']['x'],b['self']['z'])
        d0=math.dist(A,pa)
        dplayer=math.dist(B,pa)-d0     # the player's move alone
        dpig=math.dist(A,pb)-d0        # the piglin's move alone
        if dplayer<0: closedP-=dplayer
        else: openedP+=dplayer
        if dpig<0: closedG-=dpig
        else: openedG+=dpig
        if any(e.startswith('hit-taken') for e in b['events']+a['events']) and dplayer>0: kb+=1; kbopen+=dplayer
    print(f"{label}: the player closed {closedP:.1f} and drew off {openedP:.1f} (of it {kbopen:.1f} in {kb} hit ticks); the piglin came on {closedG:.1f} and drew off {openedG:.1f}")
