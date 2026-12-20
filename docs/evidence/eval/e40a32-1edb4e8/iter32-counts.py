"""E-40 iteration 32 (lead, 2026-12-15): marker and change-line counts per seed, for 31 and 32 alike.
Each count is of console lines; numbers are per seed. A death's cause is the eval-result's, read for "lava"/"drown"/"burn".
- torch laps: as iter31-counts.py (place a torch at P, then the same player breaks P before placing there again).
- drain: goal lines naming "Cast: let the water drain" (F-22c128); spells = runs of them by a player with no other goal step between.
- dq: "F-25c4dq-marker" lines (F-25c4dq #528).
- do1: "F-25c4do1: the move elsewhere" lines (#526), split "goes to" (up or turned) and "every heading toward water".
- ds: "F-25c4ds: ... fills the lava ... from where it stands" (#535's cast-approach marker).
- swim: goal lines naming "Get out of the water: back to dry ground it stood on" (#537's label).
- turned: "heading turned for ground" lines (#532, dh5).
- bx2: "F-25c4bx2-marker" lines (#534).
- dr: "F-25c4dr-marker" lines (#520).
- wait: "WAITING" lines (#515).
- instant: "native_goto COMPLETED [dig toward elsewhere: advance]" where that player's next goal line stands on the
  same block as the goal line that issued it (an arrival with no move).
- toldlava: goal lines naming "Tunnel past liquid toward lava".
Usage: python3 -I iter32-counts.py <build>...   (prints a TSV row per build and seed, then a total row per build)
"""
import re,sys,glob,json,collections
GOAL=re.compile(r'\]: (\w+) goal at (-?\d+ -?\d+ -?\d+): (.*)$')
PLACE=re.compile(r'\]: (\w+) native_place COMPLETED \[Place a torch at (-?\d+, -?\d+, -?\d+)\]')
BREAK=re.compile(r'\]: (\w+) native_break COMPLETED \[[^\]]*?(-?\d+, -?\d+, -?\d+)\]')
ADV=re.compile(r'\]: (\w+) native_goto COMPLETED \[dig toward elsewhere: advance\]')
SIMPLE={'dq':'F-25c4dq-marker','do1':'F-25c4do1: the move elsewhere','ds':'F-25c4ds: ','turned':'heading turned for ground',
        'bx2':'F-25c4bx2-marker','dr':'F-25c4dr-marker','wait':']: WAITING '}
COLS=['laps','drain','drainSpells','dq','do1','do1up','do1water','ds','swim','turned','bx2','dr','wait','instant','toldlava','lavaDeaths','drownDeaths','deaths']
print('build\tseed\t'+'\t'.join(COLS))
for b in sys.argv[1:]:
    tot=collections.Counter()
    for f in sorted(glob.glob(f'/home/user/Kindred-MC/run/eval/{b}/*/console.txt'),key=lambda p:p.split('/')[-2]):
        seed=f.split('/')[-2]; c=collections.Counter(); placed={}; lastgoal={}; pend={}; indrain={}
        for l in open(f,errors='replace'):
            for k,s in SIMPLE.items():
                if s in l: c[k]+=1
            if 'F-25c4do1: the move elsewhere' in l: c['do1water' if 'every heading toward water' in l else 'do1up']+=1
            m=GOAL.search(l)
            if m:
                p,at,lab=m[1],m[2],m[3]
                if p in pend:
                    if pend.pop(p)==at: c['instant']+=1
                if 'Cast: let the water drain' in lab:
                    c['drain']+=1
                    if not indrain.get(p): c['drainSpells']+=1
                    indrain[p]=True
                else: indrain[p]=False
                if 'Get out of the water: back to dry ground it stood on' in lab: c['swim']+=1
                if 'Tunnel past liquid toward lava' in lab: c['toldlava']+=1
                lastgoal[p]=at; continue
            m=ADV.search(l)
            if m and m[1] in lastgoal: pend[m[1]]=lastgoal[m[1]]; continue
            m=PLACE.search(l)
            if m: placed[(m[1],m[2])]=True; continue
            m=BREAK.search(l)
            if m and placed.get((m[1],m[2])): c['laps']+=1; placed[(m[1],m[2])]=False
        try:
            r=json.load(open(f.replace('console.txt','eval-result.json')))
            for pl in r['players'].values():
                for d in pl.get('deaths',[]):
                    c['deaths']+=1; cs=d.get('cause','').lower()
                    if 'lava' in cs or 'burn' in cs or 'fire' in cs: c['lavaDeaths']+=1
                    if 'drown' in cs: c['drownDeaths']+=1
        except Exception as e: print('#',b,seed,'no eval-result',e,file=sys.stderr)
        tot.update(c); print(f'{b}\t{seed}\t'+'\t'.join(str(c[k]) for k in COLS))
    print(f'{b}\tALL\t'+'\t'.join(str(tot[k]) for k in COLS))
