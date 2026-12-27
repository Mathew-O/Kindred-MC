import sys
from food import *
# ---- what silences the floor, with an empty bag, out of the Nether, in the Iron stage or the End trip's Prepare and Nether legs
TOG=16
def groups(w):
    x=w.lower()
    if re.search('fight back|outmatched|take cover|back off|run from|hole up',x): return 'a mob: fight, cover, back off'
    if 'hurt and out of food' in x: return 'hurt and out of food'
    if re.search('for the night|daylight|shelter',x): return 'the night: shelter and waiting'
    if re.search('water|swim|ashore|afloat|breath',x) and not re.search('lava and water|fill|bucket',x): return 'out of the water'
    if re.search('no progress here|no way on|elsewhere|waiting for a feasible',x): return 'stuck: try elsewhere, no step'
    if re.search('weapon first|a sword|armour|plate',x) and 'kit' not in x: return 'arming first'
    if re.search('recover dropped|own drops|its drops',x): return 'own drops'
    if re.search('cast|lava and water|obsidian|frame|light it|flint',x): return 'casting its frame, flint'
    if re.search('animals|hunt |approach|game|food|fish',x): return 'food: a step of its own'
    if re.search('inventory full|drop surplus',x): return 'inventory full'
    if re.search('logs|wood|sticks|planks|sapling|tree',x): return 'wood and sticks'
    if re.search('fuel|coal|smelt|furnace|cook',x): return 'coal, fuel, smelting'
    if re.search('iron ore|mine iron',x): return 'mining iron'
    if re.search("nether trip's kit|kit:",x): return "the trip's kit"
    if re.search('walk to the portal|way to the portal|dig down to the portal|through the portal|up to the portal',x): return 'on to the portal'
    if re.search('on the way|follow|gather|end fight|spare',x): return 'things for later on the way'
    return 'other'
H=collections.defaultdict(collections.Counter);KN=collections.defaultdict(collections.Counter);mom={};ex=collections.defaultdict(collections.Counter)
for b in B:
  for s in SEEDS:
    for p in NAMES:
      herds={} # place -> [x,z,t,n]: remembered through deaths, as the atlas is
      n=0
      while (b,s,p,n) in V:
        v=V[b,s,p,n];kind='first' if v['first'] else 'later';pos=None;empty=True;neth=False;floor=(None,-9e9);g=None;prev=v['t0'];h=20.0;M=[]
        for t,l in v['ev']:
            d=min(t-prev,600)
            if d>0 and empty and not neth and g:
                stage='Iron' if g.startswith('Iron') else 'End: '+('Prepare' if 'Prepare' in g.split(' - ')[0] else 'Nether') if re.match(r'End: (Prepare|Nether)',g) else None
                if stage and prev-floor[1]>60:
                    q=groups(re.sub(r'^(Iron|End: \w+): ','',g)); k=(kind,'Iron' if stage=='Iron' else 'End trip'); H[k][q]+=d
                    day=prev%24000<12500; near=min((((a[0]-pos[0])**2+(a[1]-pos[2])**2)**.5 for a in herds.values()),default=1e9) if pos else 1e9
                    if near<=48:
                        KN[k][q]+=d
                        if day and h>=12: ex[k][q]+=d;M.append((prev,near,q,d))
            prev=t
            m=re.match(p+r' food in the bag: (\d+)',l)
            if m: empty=int(m[1])==0
            m=re.search(r'through the portal from (\w+)',l)
            if m: neth=m[1]=='overworld'
            if re.match(p+r' food floor: ',l): floor=(1,t)
            x=hp(l)
            if x is not None: h=x
            m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m: pos=(int(m[1]),int(m[2]),int(m[3])); g=m[4]
            def put(x,z,cnt):
                for c in [c for c,a in herds.items() if (a[0]-x)**2+(a[1]-z)**2<=TOG**2]: del herds[c]
                if cnt>0: herds[(x,z)]=[x,z,t,cnt]
            m=re.search(r'hunt: strikes an? (\w+), (\d+) of its kind in sight',l)
            if m and pos: put(pos[0],pos[2],int(m[2])-1)
            m=re.search(r'last saw game at (-?\d+), (-?\d+), (-?\d+)',l) 
            if m and 'COMPLETED' not in l and 'BLOCKED' not in l: put(int(m[1]),int(m[3]),1)
            m=re.search(r'(strikes off )?where it saw animals[,:] .*? at (-?\d+), (-?\d+), (-?\d+)',l)
            if m: put(int(m[2]),int(m[4]),0 if m[1] else 1)
            elif re.search(r'Back to where it saw animals at (-?\d+), (-?\d+), (-?\d+)',l):
                m=re.search(r'animals at (-?\d+), (-?\d+), (-?\d+)',l); put(int(m[1]),int(m[3]),1)
            if re.search('COMPLETED \[To where it last saw game',l) and pos: put(pos[0],pos[2],0)
        mom[b,s,p,n]=M; n+=1
print('=Q')
for k in H:
    T=sum(H[k].values()); print(k,'silent, bag empty %.1f h'%(T/72000),'| game known within 48: %.1f h'%(sum(KN[k].values())/72000),'| and by day and well: %.1f h'%(sum(ex[k].values())/72000))
    for q,x in H[k].most_common(12): print('    %5.1f h'%(x/72000),q,'| known %.2f'%(KN[k][q]/72000),'| day, well %.2f'%(ex[k][q]/72000))
# ---- deaths with such a moment in the ten minutes before the last going down (or, never down, before the death)
hit=0;hit64=0;n64=0;hits=[]
for key_,v in V.items():
    if not v['dead']: continue
    en=sorted(e for e in v['entries'] if e[0]<v['t1']); e=en[-1] if en else None; ref=e[0] if e else v['t1']
    m=[x for x in mom[key_] if ref-12000<=x[0]<=ref]; ticks=len(m)
    down0=e is not None and e[2]==0 and e[1]=='below'; 
    # still below at the death
    inb=down0 and not any(t>e[0] and y>=58 for t,y in v['Y'])
    n64+=inb
    if m: hit+=1; hits.append((key_,round((ref-m[-1][0])/1200,1),round(m[-1][1]),m[-1][2],e[1:] if e else None)); hit64+=inb
print('deaths with such a moment in the ten minutes before going down (or dying, if never down):',hit,'of',sum(v['dead'] for v in V.values()),'| of those who died below having gone with nothing',hit64,'of',n64)
e0=[x for x in hits if x[4] is None or x[4][1]==0]; print('of them with nothing in the bag as it went down, or never down',len(e0)); 
from collections import Counter
print(Counter(x[3] for x in e0).most_common())

RIGHT={'a mob: fight, cover, back off','arming first','own drops','hurt and out of food','the night: shelter and waiting','out of the water'}
import collections
def tally(keys,nm):
    r=collections.Counter()
    for k in keys:
        v=V[k]; en=sorted(e for e in v['entries'] if e[0]<v['t1']); e=en[-1] if en else None; ref=e[0] if e else v['t1']
        m=[x for x in mom[k] if ref-12000<=x[0]<=ref]; f=[x for x in m if x[2] not in RIGHT]
        empty=e is None or e[2]==0
        r['deaths']+=1; r['any moment']+=bool(m); r['any, and nothing held then']+=bool(m) and empty; r['not in what comes first']+=bool(f) and empty; r['the same, ten seconds or more']+=sum(x[3] for x in f)>=200 and empty; r['the same, near 24']+=empty and sum(x[3] for x in f if x[1]<=24)>=200
    print(nm,dict(r))
dead=[k for k,v in V.items() if v['dead']]; tally(dead,'all deaths')
def below0(k):
    v=V[k];en=sorted(e for e in v['entries'] if e[0]<v['t1'])
    return en and en[-1][1]=='below' and en[-1][2]==0 and not any(t>en[-1][0] and y>=58 for t,y in v['Y'])
tally([k for k in dead if below0(k)],'died below, gone down with nothing')
A=[('202','Kindred',140123),('20261030','Kindred',102987),('20261030','Echo',131341),('20261030','Echo',266679),('303','Kindred',109241),('303','Sol',268220),('303','Echo',162759),('31102026','Sol',174882),('404','Kindred',193994),('606','Kindred',80033),('606','Kindred',215385),('606','Echo',176656),('707','Kindred',110703),('707','Kindred',246960),('707','Kindred',274944),('707','Sol',29323),('707','Sol',180680),('707','Sol',203997),('707','Sol',226232),('8675309','Sol',196182)]
tally([next(k for k,v in V.items() if k[:3]==('c74',s,p) and abs(v['t1']-T)<=2 and v['dead']) for s,p,T in A],'the 20')
