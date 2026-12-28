# F-25c6i34: each recorded blaze fight at a ledge: health lost, hits on the player, tick at which refused steps counted without going back would reach 40, what came next
import json,glob,re,bisect
from statistics import median
T=re.compile(r'^\[(..:..:..)\] \[Server thread/INFO\]: (.*)')
pl={}
for g in ('c16a','c16b','c17'):
  for d in glob.glob(f'i33/enc/{g}-*'):
    seed=d.split('-')[-1]
    try: pl[(g,seed)]={u['uuid']:u['name'] for u in json.load(open(f'g2/{g}/{seed}/usercache.json'))}
    except Exception as e: print(e)
rows=[]
for d in sorted(glob.glob('i33/enc/*')):
  g,seed=d.split('/')[-1].split('-')
  for p in glob.glob(d+'/*/*.jsonl'):
    F=[json.loads(x) for x in open(p)];h,F=F[0],F[1:]
    if not F or not F[0]['seen'] or F[0]['seen'][0]['type']!='blaze': continue
    back=[f['decision'].startswith('back from') for f in F]
    if sum(back)<.15*len(F): continue
    n=0;at=None
    for i,b in enumerate(back):
        n+=b
        if n>40 and at is None: at=i
    hp=[f['self']['health'] for f in F]; lost=sum(max(0,a-b) for a,b in zip(hp,hp[1:]))
    lostafter=sum(max(0,a-b) for a,b in list(zip(hp,hp[1:]))[at or len(hp):])
    s=[x['seen'][0] for x in F if x['seen'][0].get('dx') is not None]
    rows.append((g,seed,h['start'],h['player'],len(F),lost,sum('hit-taken' in e for f in F for e in f['events']),sum('blocked' in e for f in F for e in f['events']),at,lostafter,median((a['dx']**2+a['dz']**2)**.5 for a in s),F[0]['self'],h['outcome']))
print(len(rows)); json.dump(rows,open('i33/ledge.json','w'))
for r in sorted(rows): print(*[('%.1f'%x if isinstance(x,float) else x) for x in r[:3]],pl.get((r[0],r[1]),{}).get(r[3],r[3][:6]),*[('%.1f'%x if isinstance(x,float) else x) for x in r[4:11]],'at %.0f %.0f %.0f'%(r[11]['x'],r[11]['y'],r[11]['z']),r[12][:22])
