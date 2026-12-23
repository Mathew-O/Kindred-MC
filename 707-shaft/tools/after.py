"""For each run: Sol 1,200 ticks after crossing in one line, and for each touch of lava or fire the block it stood on before.
usage: after.py NAME...   (needs steps.jsonl, from the late-note add-on)"""
import json,re,sys
from pathlib import Path
O=Path('tw/out'); counted=died=0
for n in sys.argv[1:]:
    d=O/f'{n}-stage/707-r1'; S=[x for x in map(json.loads,open(d/'steps.jsonl')) if x['player']=='Sol'] if (d/'steps.jsonl').exists() else []
    con=open(d/'console.txt',errors='replace').read()
    head=len(re.findall(r'Sol leg made no headway',con))
    lines={k:len(re.findall(r'\]: Sol[^\n]*'+k,con)) for k in ('saw lava under it','walks on','does not hop')}
    if not (d/'steps.jsonl').exists() and 'We Need to Go Deeper' in con: print(f'{n}: crossed, but played without the step note; not read'); continue
    if not S: print(f'{n}: never crossed; headway clock {head}'); continue
    cross=S[0]['tick']; W=[x for x in S if x['since']<=1200]
    dead=next((x for x in W if x['dead']),None); full=any(x['since']==1200 for x in S)
    why=re.search(r'Sol died at ([^\n]*?) \(tick (\d+)',con[con.find('We Need to Go Deeper'):]) if dead else None
    if dead:
        by=why[1] if why else 'dead, no line'; hot=bool(re.search(r'lava|burn|fire|flames',by)); counted+=1; died+=hot
        print(f"{n}: crossed {cross}; DEAD at +{dead['since']}: {by}; {'COUNTS' if hot else 'other death'}; headway {head}; {lines}")
    elif full:
        counted+=1; e=next(x for x in S if x['since']==1200); g=[x for x in W if x['since']>=900]
        span=max(max(abs(a['at'][i]-e['at'][i]) for i in (0,2)) for a in g)
        print(f"{n}: crossed {cross}; alive at +1200, health {e['health']}, at {e['at']} on {e['on']}{'; not 3 blocks from there in its last 300 ticks' if span<3 else ''}; headway {head}; {lines}")
    else: print(f'{n}: crossed {cross}; ended before +1200, not counted; headway {head}; {lines}')
    was=False
    for x in W:
        hot=x['lava'] or x['fire']
        if hot and not was: print(f"     +{x['since']} {'lava' if x['lava'] else 'fire'} at {x['at']}, off {x['stood']}")
        was=hot
print(f'counted {counted}, died in lava or burned {died}')
