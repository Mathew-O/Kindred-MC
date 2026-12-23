import sys,glob,json,re
import statistics as S
from ey import errands
from collections import Counter
for c in('c13','c14'):
    O=[]
    for f in sorted(glob.glob(c+'/con/*')): O+=errands(f)
    n0=len(O); O=[o for o in O if not (o['since'] is not None and o['since']<=60) and o['t1']-o['t0']>20]
    print('##',c,n0,'->',len(O)); e=lambda o:re.sub(r':.*','',o['end']).replace('got meat','ate')
    print(' ends',Counter(map(e,O)).most_common(),'| ate then died',sum(bool(o.get('fed')) for o in O))
    def rate(name,sel):
        X=[o for o in O if sel(o)]; print('  %-34s n %3d died %2d ate %2d'%(name,len(X),sum(e(o)=='died' for o in X),sum(e(o)=='ate' for o in X)))
    arm=lambda o:o['hf'][2] if o['hf'] else None
    rate('no armour',lambda o:arm(o)==0 or o['hf'] is None and o['since']); rate('armour',lambda o:(arm(o) or 0)>0)
    rate('begins at dawn (22500-24000,0-500)',lambda o:o['tod']>=22500 or o['tod']<500); rate('begins by day',lambda o:500<=o['tod']<12000); rate('begins after 12000',lambda o:12000<=o['tod']<22500)
    rate('saw or remembered an animal',lambda o:o['saw']); rate('never',lambda o:not o['saw'])
    rate('begins under Y 50',lambda o:o['y0']<50); rate('begins Y 50 or up',lambda o:o['y0']>=50)
    rate('went over 100 off',lambda o:o['far']>100); rate('fished',lambda o:o['fish'])
    rate('a mate within 48',lambda o:any(m[0]<=48 for m in o['mates'])); rate('a mate within 48 with food',lambda o:any(m[0]<=48 and (m[1] or 0)>0 for m in o['mates'])); rate('any mate with food',lambda o:any((m[1] or 0)>0 for m in o['mates']))
    D=[o for o in O if e(o)=='died']
    print('  died: ticks from start',sorted(o['dt'] for o in D)); print('  far',sorted(round(o['far']) for o in D)); print('  by',Counter(re.search(r': \w+ (.*?) \(tick',o['dline'])[1] for o in D).most_common())
    print('  died at time of day',Counter('night' if 'night' in o['dline'] else 'day' for o in D),sorted((o['t0']+o['dt'])%24000 for o in D)); print('  weapon last held',Counter((o['hf'] or [0,0,0,'?'])[3] for o in D)); print('  since last death',sorted(o['since'] for o in D if o['since'] is not None),'first life',sum(o['since'] is None for o in D))
    print('  total hours',round(sum(o['t1']-o['t0'] for o in O)/72000,1),'len median',S.median(o['t1']-o['t0'] for o in O))
    if c=='c14':
        I=Counter(); k=0
        for o in D:
            t=o['t0']+o['dt']; T=int(re.search(r'tick (\d+)',o['dline'])[1])
            for p in glob.glob(f"c14/{o['seed']}/{o['seed']}/replays/*/{o['w']}-{T}/replay.json"):
                j=json.load(open(p)); inv=str(j['inventory']); k+=1; its=[x for x in('rotten_flesh','spider_eye','fishing_rod','wheat','bow','arrow','stone_sword','iron_sword','_bed','bread','apple','string','stick') if x in inv]
                print('   ',o['seed'],o['w'],T,'health',round(j['health'],1),'food',j['food'],its)
                for x in its: I[x]+=1
        print('  replays',k,I)
