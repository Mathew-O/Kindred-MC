"""e40c19's stuck windows by cause: official and missed by parts, and the stays the clock doesn't count. Rules first, what was read by hand in HAND; the stays the
clock doesn't count are unclocked_stays.py -v's, listed in U. python3 causes.py RUN PARTS.json ROWS.csv"""
import json,re,sys,csv,collections
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[5]/'tools'/'eval'))
import stuck_by_change as S
R=Path(sys.argv[1])
C=dict(r1='sent to a stand by its lit portal that no way leads to',wall='shut in behind its own wall, no pickaxe',hand='climbs by hand, no pickaxe',
 night='held for food, by night, deep',near='held for food, near the surface or by day',water='in the water and out again',wide='under wide water, no pickaxe, no step',nostep='no step in its plan',
 back='its own way back refused, begun again',fish='fishes',look='looks for wood or animals up and down on top',settle='waits for gravel that hangs',turn='its walk to the portal and a climb take turns',
 cave='in the flooded cave over its portal, this and that by turns',table='its table and a climb for food take turns',team="waits for the team's portal",lost='lost for good, in a fight',hole='behind its wall, a mob outside',slow='slow work, or many short things')
ROW=dict(r1='F-25c6r1',wall='F-25c4hx',wide='F-25c4eo6',hand='F-25c4hg',night='F-25c4ea5',water='F-25c4eo7',back='F-25c4hr',nostep='F-25c4fp',look='F-25c4hv',lost='F-22c265',table='F-25c4hr',turn='F-35c2')
HAND={('505','Kindred',205880):'settle',('8675309','Kindred',61260):'team',('606','Kindred',154160):'table',('606','Kindred',177900):'table',('20261030','Sol',166287):'lost',
 ('606','Kindred',258140):'wide',('404','Sol',205520):'wide',('404','Sol',159500):'wall',('303','Sol',31880):'slow',('8675309','Echo',143340):'water',('505','Sol',53120):'back',('20261030','Echo',160920):'back',
 ('20261030','Echo',276480):'look'}
def water(goals): return sum(v for g,v in goals.items() if re.search('Get out of the water|in deep water',g))>=.33*max(1,sum(goals.values()))
def cat(o,goals,st):
    k=(o['seed'],o['who'],st)
    if k in HAND: return HAND[k]
    if k[:2]==('505','Sol') and o['a']<233000 and not water(goals): return 'hand' if sum(v for g,v in goals.items() if 'by hand' in g)>=.4*max(1,sum(goals.values())) else 'cave'
    if k[:2]==('606','Sol'): return 'r1' if o['a']<152000 else 'wall' if o['a']>=220000 else 'hand'
    n=max(1,sum(goals.values())); sh=lambda rx: sum(v for g,v in goals.items() if re.search(rx,g))/n
    hold=sh('Look for food before going through')
    if hold>=.4:
        y=o['pos'][1]; nt=sum(1 for t in range(int(o['a']),int(o['b']),20) if 13000<=t%24000<23000)*20/(o['b']-o['a'])
        return 'night' if nt>=.5 and y<=50 else 'near'
    if sh('Get out of the water|in deep water')>=.33: return 'water'
    if sh('waiting for a feasible')>=.4: return 'nostep'
    if sh('Fish for food|To the water to fish|Rod to hand')>=.4: return 'fish'
    if sh('Explore (west|east|north|south) for (logs|animals)|Explore for animals|Cut through .* for (logs|animals)')>=.5: return 'look'
    if sh('by hand')>=.4: return 'hand'
    w,c=sh('Walk to the portal|Make a way to the portal|Dig down to the portal'),sh('Climb to find another way|climb away')
    if w>=.15 and c>=.15 and w+c>=.6: return 'turn'
    return 'slow'
def main():
    parts=json.load(open(sys.argv[2])); P={}; rows=collections.OrderedDict()
    for o in parts:
        p=P.setdefault(o['seed'],S.players(R/o['seed']))[o['who']]; g=collections.Counter()
        for x,n in zip(p.goals,p.goals[1:]+[(p.total,0,'')]):
            d=min(n[0],o['b'])-max(x[0],o['a'])
            if d>0: g[x[2]]+=d
        if o['m']<=0: continue
        k=(o['seed'],o['who'],o['stay'],cat(o,g,int(o['stay'])))
        rows[k]=rows.get(k,0)+o['m']
    out=[(s,w,int(t),round(m,1),'official or missed',C[c],ROW.get(c,''),c) for (s,w,t,c),m in rows.items()]
    U=[('8675309','Echo',59430,63.2,'water'),('606','Sol',214989,32.9,'wall'),('20261030','Echo',186058,20.6,'water'),('20261030','Echo',234696,7.9,'water'),('20261030','Echo',218917,7.6,'water'),('303','Sol',49109,6.9,'hand'),
       ('303','Sol',185134,6.4,'hand'),('8675309','Kindred',232535,5.9,'hole'),('8675309','Sol',61338,4.8,'hole'),('202','Echo',240396,4.0,'hole'),('31102026','Echo',278919,3.9,'hole'),('101','Kindred',239226,3.8,'hand'),
       ('303','Echo',238937,3.7,'hole'),('505','Echo',276679,3.6,'water'),('20261030','Kindred',274621,3.5,'hand'),('606','Sol',155590,3.4,'hand'),('505','Sol',85820,3.2,'water'),('606','Sol',188584,2.3,'hand'),('505','Sol',76906,1.5,'water')]
    out+=[(s,w,t,m,'clock not running',C[c],ROW.get(c,''),c) for s,w,t,m,c in U]
    tot=collections.Counter(); win=collections.Counter(); games=collections.defaultdict(set); per=collections.defaultdict(collections.Counter)
    for s,w,t,m,col,c,r,k in out: tot[k]+=m; win[k]+=1; games[k].add(s); per[s][k]+=m
    for k,m in tot.most_common(): print(f'{m:6.1f} {win[k]:3} {len(games[k])} {C[k]} [{ROW.get(k,"")}]',sorted(games[k]) if m<200 else '')
    built={'night','look'}; filed=built|{'lost','water','hand','back','table','turn','wall','r1','wide'}
    four={'101':32.7,'202':19.5,'20261030':162.4,'303':26.3,'31102026':27.9,'404':39.0,'505':87.5,'606':139.6,'707':41.3,'8675309':119.2}
    for nm,q in (('built',built),('filed',filed)):
        left={s:round(four[s]-sum(v for k,v in per[s].items() if k in q),1) for s in four}
        print(nm,left,'mean',round(sum(left.values())/10,1),'under 24',sum(v<24 for v in left.values()))
    print('all',round(sum(tot.values()),1))
    for s in per: print(s,round(sum(per[s].values()),1),' '.join(f'{k}:{v:.1f}' for k,v in per[s].most_common()))
    with open(sys.argv[3],'w',newline='') as f:
        w=csv.writer(f); w.writerow('seed,player,tick,minutes,column,cause,row'.split(','))
        for o in sorted(out,key=lambda o:(o[0],o[1],o[2])): w.writerow(o[:7])
    return out
if __name__=='__main__': main()
