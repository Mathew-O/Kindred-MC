# Groups of begin.json by where each death began, with each group's figures. Run after begin.py.
import json,collections,re,statistics
R=json.load(open('begin.json'))
G=[('already under 10 health, nothing to eat (hungry)',lambda r:'too hungry' in r['shape']),
   ('getting out of the water',lambda r:re.search(r'Get out of the water|Fill a bucket|to fish',r['goal']+' '+r['at_death'])),
   ('night: waiting for daylight, digging in, a bed',lambda r:re.search(r'daylight|Dig in for the night|shelter for the night|bed',r['goal'])),
   ('climbing toward the surface',lambda r:re.search(r'Climb toward the surface|Climb to find another way|Climb out',r['goal'])),
   ('at iron, obsidian or a cast, below',lambda r:re.search(r'iron ore|Branch mine|Tunnel past|Dig down|Cast|obsidian|Explore the cave|light the way',r['goal'],re.I)),
   ('its pack full: dropping surplus',lambda r:re.search(r'inventory full|Drop surplus',r['goal'])),
   ('back for what it dropped at its death',lambda r:re.search(r'dropped at death|Recover dropped',r['goal'])),
   ('gathering flint, string, gold, gravel',lambda r:re.search(r'flint|string|gold|gravel',r['goal'],re.I)),
   ('held: no progress, no way on, stuck in a wall',lambda r:re.search(r'no progress|no way on|stuck in a wall|waiting for a feasible|Wait for the drop',r['goal'])),
   ('at the surface: logs, a table, a sword, shield, food',lambda r:re.search(r'logs|crafting|planks|sword|shield|Food before|animals|water bucket',r['goal'],re.I)),
   ('other or not read',lambda r:True)]
out=collections.OrderedDict((n,[]) for n,_ in G)
for r in R:
    for n,f in G:
        if f(r): out[n].append(r); r['group']=n; break
json.dump(R,open('begin.json','w'),indent=0)
med=lambda v:statistics.median(v) if v else None
for n,m in out.items():
    if not m: continue
    games={(r['batch'],r['seed']) for r in m}
    h=[float(r['health']) for r in m if r['health']]; fo=[int(r['food']) for r in m if r['food']]
    rows=collections.Counter(x for r in m for x in (r['planned'].split()+([r['reached']] if r['reached'] else [])))
    print(f"{n}: {len(m)} deaths in {len(games)} games (e40c18 {sum(r['batch']=='e40c18' for r in m)}, e40c19 {sum(r['batch']=='e40c19' for r in m)}, e40c20 {sum(r['batch']=='e40c20' for r in m)}); "
          f"health {med(h)}, food {med(fo)}; ticks to death median {med([r['trouble'] for r in m])}, 200+ {sum(r['trouble']>=200 for r in m)}; night {sum(r['day']=='night' for r in m)}; "
          f"first life {sum(r['life']==1 for r in m)}; foes {dict(collections.Counter(r['foe'] or '?' for r in m).most_common(4))}; rows {dict(rows.most_common(5))}; none {sum(not r['planned'].strip() and not r['reached'] for r in m)}")
