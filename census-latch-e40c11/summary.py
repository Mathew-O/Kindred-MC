import json, re, sys
from collections import defaultdict
OUT = sys.argv[1]
DATA = sys.argv[2]  # the e40c11/ folder of claude/corpus-data-e40c11-consoles-1222
sp = json.load(open(OUT + '/spells.json'))
res = {s: json.load(open(DATA + '/e40c11-97a9e8f-%s-eval-result.json' % s)) for s in ['101', '202', '20261030', '303']}
P = ['Kindred', 'Sol', 'Echo']


def steps_of(x):
    out = []
    for part in re.split(r'; (?=[A-Z_]+ \()', x['steps'] or ''):
        m = re.match(r'(\w+) \((.*)\): (.*)$', part)
        if not m: continue
        why = m[2]
        why = re.sub(r'^Food before going through: hunt an animal in sight$', 'Food before going through', why)
        why = re.sub(r'^Out of food; hunt an animal in sight$', 'Out of food', why)
        why = re.sub(r'^Food before going through: look for animals$', 'Food before going through', why)
        out.append(('%s "%s"' % (m[1], why), m[3]))
    return out


def held(x):
    f = x['food_start']
    if not f or x['food_near_age'] is None or abs(x['food_near_age']) > 1200: return None
    m = re.search(r'food floor: (\d+) of|holds (\d+) edible', f[0])
    return int(m[1] or m[2])


def sight(x):
    return bool(x['sight_start']) or bool(x['sight_during'])


def m(t): return t / 1200


L = []
L.append('# Prepare-latch census, e40c11 (97a9e8f), seeds 101, 202, 20261030, 303\n')
L.append('Read-only census of the four gzipped consoles and eval-result.json files. Scripts: `census.py` (spells, `spells.csv`, `spells.json`) and `summary.py` (this file), in this folder.\n')
L.append('## Definition of a latched spell\n')
L.append('''Taken from the source at 97a9e8f (`PortalRunCampaign.legHeadway`, `LegHeadwayClock`, `StrongholdLeg`):

* When the End trip's Prepare stage has no step that gives a task, its headway is `waiting for a feasible step (Prepare)`, target `-`, distance `-progressMarks`. After 3,600 ticks of *working* passes at that key with no new best, the leg logs `X leg made no headway: waiting for a feasible step (Prepare), -, 3601 ticks, best -N off (F-25c6k3)`, counts a stuck spell (its tick is the matching entry of eval-result `stuck[]`), and, since this stage is "one spell a stall", sets the clock spent (`spellCountedOnce`).
* **A latched spell starts at that line** and lasts while the key stays the same and no headway is made. While it lasts, every tick of a *working* pass (not a wait: dug in, a passive step such as "Climb to find another way", the leg's own move elsewhere, or another step of the plan with no headway of its own) is added to `legLatchedTicks`. It **ends** at the first headway (a new progress mark: a record gain in the tracked materials or a new 8x8x8 cell stood on outside the leg's move elsewhere) or a change of key / leg reset (another End stage with headway, another goal). **The end is never logged.**
* So each spell's latched ticks are fixed by counters, not by the end line: `leg still without headway 3601 ticks after its spell: ... N ticks latched in all` gives the run's cumulative total at a moment when the current spell had latched exactly the logged 3601 (worked == latched within a spell), and eval-result `legLatchedTicks` gives the final total. Blocks of spells between two such anchors have an exact total; a block of one spell is exact; inside a multi-spell block each spell is bounded by its wall window: the latch must end at least 3,601 ticks before the same player's next spell (it needs headway and then 3,601 more worked ticks), or by the run end (288,000), or when the player's goal lines leave `End: Prepare` (used as an upper bound; 2 spells).
* `minutes` = latched game minutes (latched ticks / 1200), exact or `lo-hi`. `end_tick` = `start+latched_lo .. upper bound`. Start ticks are the eval `stuck[]` ticks (all 51 matched within 400 ticks of the interpolated line time). Other line ticks are interpolated by wall clock between the `Evaluation run: thinking at tick N` lines (every 12,000 ticks); expect a few hundred ticks of error. 200 ticks of slack were allowed on wall windows (eval and campaign tick counters differ by ~160).
''')
L.append('## Totals per seed and player\n')
L.append('| seed | player | spells | latched min (sum of per-spell, lo-hi) | legLatchedTicks/1200 | anchors used | "waiting for a feasible step" goal-state time in windows (min, cross-check) |')
L.append('|---|---|---|---|---|---|---|')
for s in ['101', '202', '20261030', '303']:
    for p in P:
        xs = [x for x in sp if x['seed'] == s and x['player'] == p]
        F = res[s]['players'][p].get('legLatchedTicks', 0)
        lo = sum(x['L_lo'] for x in xs); hi = sum(x['L_hi'] for x in xs)
        anchors = sum(1 for x in xs if 'still' in x)
        ws = sum(x['waitstate_ticks'] for x in xs)
        L.append('| %s | %s | %d | %.1f-%.1f (blocks sum exactly to %.1f) | %.1f | %d "latched in all" lines + final | %.1f |' % (
            s, p, len(xs), m(lo), m(hi), m(F), m(F), anchors, m(ws)))
L.append('''
The per-spell latched ticks are derived from the counters, so they sum exactly to `legLatchedTicks` by construction; every "latched in all" anchor was consistent (no block came out negative or above its wall window, except 101 Kindred: 73,382 latched against a 73,380-tick window from its stuck tick to 288,000, within the counters' offset). The independent cross-check is the time the player's goal line read `End: Prepare: waiting for a feasible step` inside the windows: it tracks the latched totals closely where the latch held to the window's end (101 Echo 141.8 latched vs ~141.8 in that state; 101 Kindred 61.2 vs ~61.3), and exceeds them where the latch probably ended early in the window (it counts wall time in that state after the latch too). Every latch line in these logs is the Prepare stage: no other stage made a `leg made no headway` line, so all of `legLatchedTicks` is Prepare latch. 202's three players: Kindred and Echo 0 (never latched), Sol 1 tick.
''')
# by step
by = defaultdict(lambda: [0, 0, 0]); combo = defaultdict(lambda: [0, 0, 0]); status = defaultdict(set)
for x in sp:
    st = steps_of(x)
    for name, stat in st:
        by[name][0] += x['L_lo']; by[name][1] += x['L_hi']; by[name][2] += 1; status[name].add(stat)
    key = ' + '.join(n for n, _ in st)
    combo[key][0] += x['L_lo']; combo[key][1] += x['L_hi']; combo[key][2] += 1
L.append('## Latched minutes by waited-on step\n')
L.append('Steps are those of the spell\'s own `sets aside nothing ... its steps:` line (identical in every case to the `WAITING` line\'s "the End trip\'s" list, which is logged once per spell). A spell waiting on several steps is counted under each. Every status logged was `no task`. Ranges are the sums of per-spell lo/hi.\n')
L.append('| step | spells | latched min | statuses |')
L.append('|---|---|---|---|')
for k, v in sorted(by.items(), key=lambda kv: -(kv[1][0] + kv[1][1])):
    L.append('| %s | %d | %.1f-%.1f | %s |' % (k, v[2], m(v[0]), m(v[1]), ', '.join(sorted(status[k]))))
L.append('\nBy combination (the exact list):\n')
L.append('| combination | spells | latched min |')
L.append('|---|---|---|')
for k, v in sorted(combo.items(), key=lambda kv: -(kv[1][0] + kv[1][1])):
    L.append('| %s | %d | %.1f-%.1f |' % (k, v[2], m(v[0]), m(v[1])))
# no animal
hunt = [x for x in sp if any(n.startswith(('HUNT', 'SEEK_FOOD')) for n, _ in steps_of(x))]
none_ = [x for x in sp if not sight(x)]
hunt_none = [x for x in hunt if not sight(x)]
L.append('\n## Animals in sight (the player\'s own lines only)\n')
L.append('Evidence searched in each player\'s own lines: `Approach|Hunt <cow|pig|sheep|chicken|rabbit|...>` (goal lines, native task lines, food-floor lines), `To where it last saw game`, `Land, then back to where it saw game` (a remembered sighting), and the negative food-floor statuses. Start = within 1,200 ticks of the spell start; during = from the start to the window\'s upper bound (which can run past the unlogged latch end).\n')
L.append('* Spells with no animal in sight at start and none seen during: **%d of %d**, latched %.1f-%.1f min.' % (len(none_), len(sp), m(sum(x['L_lo'] for x in none_)), m(sum(x['L_hi'] for x in none_))))
L.append('* Of the %d spells waiting on HUNT or SEEK_FOOD, with nothing in sight at start nor during: **%d**, latched %.1f-%.1f min (all HUNT-waiting spells: %.1f-%.1f min).' % (
    len(hunt), len(hunt_none), m(sum(x['L_lo'] for x in hunt_none)), m(sum(x['L_hi'] for x in hunt_none)), m(sum(x['L_lo'] for x in hunt)), m(sum(x['L_hi'] for x in hunt))))
L.append('* Spells with an animal logged:')
for x in sp:
    if sight(x):
        L.append('  * %s %s spell at %d (latched %.1f-%.1f min; latch ends between ~%d and %d): start: %s; during: %s; first: %s' % (x['seed'], x['player'], x['start'], m(x['L_lo']), m(x['L_hi']),
                 x['start'] + x['L_lo'], x['hi_end'], '; '.join(x['sight_start'][:1]) or 'none logged', x['sight_during'], x['sight_first']))
L.append('  * So only 303 Sol at 228520 has an animal logged at its start (it went after a pig within a second); in the other four the first sighting may fall after the latch ended (303 Kindred at 103860 certainly does: its latch was at most 50 ticks).')
L.append('''* Why "HUNT ... no task" so often: the food floor's hunt (`Food before going through`) is not even offered out of daylight, below ground, in a pit or hurt; the food-floor line says which (`not offered (night|below ground|in a pit|hurt|its crossing held for food)`), and only `before going through; nothing: its one look spent` / `nothing: no game in sight` mean it looked and saw no game. Per-spell counts of these statuses are in the CSV (`animal_in_sight_start`, `animal_seen_during`). The `Out of food` HUNT is not logged when it finds nothing.
''')
# held food
fh = [x for x in hunt if (held(x) or 0) > 0]
unk = [x for x in hunt if held(x) is None]
L.append('## Waiting on HUNT/SEEK_FOOD while holding edible food\n')
L.append('Food held = the count in the food-floor line nearest the spell start (`food floor: N of 3 edible ...` / `holds N edible, the floor met`), used only within 1,200 ticks of the start. The floor steps are planned only below 3 edible held; `HUNT "Out of food"` only with 0 held and food level <= 14 (or hurt and < 18), and alone (the starving case) when hurt with 0 held and food level < 18.\n')
L.append('* Spells waiting on HUNT/SEEK_FOOD while holding >= 1 edible item: **%d**, latched %.1f-%.1f min: %s.' % (len(fh), m(sum(x['L_lo'] for x in fh)), m(sum(x['L_hi'] for x in fh)),
         '; '.join('%s %s at %d (held %d, latched %.1f-%.1f min)' % (x['seed'], x['player'], x['start'], held(x), m(x['L_lo']), m(x['L_hi'])) for x in fh)))
L.append('* Waiting on them with 0 held: %d spells, latched %.1f-%.1f min.' % (len([x for x in hunt if held(x) == 0]), m(sum(x['L_lo'] for x in hunt if held(x) == 0)), m(sum(x['L_hi'] for x in hunt if held(x) == 0))))
L.append('* No food line within 1,200 ticks of the start: %d spells (%s); the step list itself bounds them (floor steps: < 3 held; `Out of food`: 0 held).' % (len(unk), '; '.join('%s %s at %d' % (x['seed'], x['player'], x['start']) for x in unk) or 'none'))
L.append('* Hunger (food level) is logged only in fight start/end lines, death lines and portal crossings, so for most spells the nearest value is many game minutes old (see `hunger_at_start`); it cannot be stated at the start of most spells.\n')
# craft
L.append('## CRAFT steps: makings\n')
cr = [x for x in sp if any(n.startswith('CRAFT') for n, _ in steps_of(x))]
withm = [x for x in cr if x['makings']]
L.append('* %d spells wait on CRAFT (spare pickaxe in %d), latched %.1f-%.1f min.' % (len(cr), sum(1 for x in cr if 'A spare pickaxe' in (x['steps'] or '')), m(sum(x['L_lo'] for x in cr)), m(sum(x['L_hi'] for x in cr))))
L.append('* Spells with any makings line (`cannot make ... not the makings`, `F-25c6q6: not walking to its table for X: not the makings`, `sets no table down`, or a `native_craft COMPLETED`) in their window:')
for x in withm:
    L.append('  * %s %s at %d (latched %.1f-%.1f min): %s; materials picked up: %s' % (x['seed'], x['player'], x['start'], m(x['L_lo']), m(x['L_hi']), x['makings'], x['mats'] or 'none'))
L.append('* All other CRAFT spells (%d): no makings line at all. `craft()` logs nothing when there is no crafting table within 16 blocks (or 4.5) and none carried to set down; then it cannot be told from the log whether the makings (3 cobblestone-type + 2 sticks) were held. Where the step list also had `CRAFT "A boat for crossing water"`, the planner held >= 5 planks (or planks + 4 x logs >= 5) at that pass, i.e. wood for sticks.\n' % (len(cr) - len(withm)))
L.append('## Evidence line formats relied on\n')
L.append('''* `X leg made no headway: waiting for a feasible step (Prepare), -, 3601 ticks, best -N off (F-25c6k3)` - spell start (tick from eval `stuck[]`).
* `X sets aside nothing: no headway while waiting for a feasible step (Prepare); its steps: ACTION (why): status; ... (F-25c6k3)` - waited-on steps.
* `WAITING X at x, y, z tick N, spell N (its clock from N), End: Prepare, ...; steps: the End trip's: ...; the portal's: ...` - same list, campaign tick (about 160 ahead of eval ticks).
* `X leg still without headway 3601 ticks after its spell: ...; one spell a stall, N ticks latched in all, still stuck time (F-25c6k3)` - cumulative latched anchor.
* `X leg waiting N ticks: <task> (waiting for a feasible step (Prepare), -) (F-25c6k3)` - a wait at the key (not latched time); `X leg's move elsewhere to P ends after N ticks, not got there (F-25c6k3)`.
* `X goal at x y z: End: <stage>: ...` (only on change) - stage, stage changes, others' activity, time in the `waiting for a feasible step` state.
* `X food floor: N of 3 edible, not offered (<why>) | before going through; <task or nothing: ...> (F-25c4ea)`, `X food floor: holds N edible, the floor met` - food held, why the hunt was or was not tried.
* `fight starts/ends ...: health H, food F, saturation S`, `X died at ...: ... (tick N, ..., hunger N, ...)`, `steps through the portal ...: food F, saturation S, food held ...` - hunger.
* `Approach|Hunt <animal>`, `To where it last saw game at ...`, `Land, then back to where it saw game` - perception.
* `cannot make R at the table in reach: <why>`, `F-25c6q6: not walking to its table for R: not the makings`, `F-25c6q3: its table carried, none placed`, `picked up N minecraft:<item>` - CRAFT makings.
* `Evaluation run: thinking at tick N` - wall-clock-to-tick anchors; eval-result `stuck[].tick`, `deaths[].tick`, `legLatchedTicks`.
''')
L.append('## What the logs cannot show\n')
L.append('''* The latch end (headway or key change) is not logged: per-spell latched minutes are exact only for spells alone between anchors (%d of %d); the rest are bounded.
* Progress marks (record gains, new ground) are not logged, so how a latch ended is inferred only as "headway before the next spell" or "left Prepare".
* Inventory is not dumped: food counts come from food-floor lines only (none at all for 101 Echo, whose steps never included food); stick/plank/cobble holdings for the spare pickaxe are unknown unless a makings line was logged.
* Hunger is logged rarely; values are often tens of game minutes old.
* "Animal in sight" is only what the player's own lines say; the `Out of food` HUNT's failed look and any sighting not acted on leave no line.
''' % (sum(1 for x in sp if x['L_lo'] == x['L_hi']), len(sp)))
open(OUT + '/summary.md', 'w').write('\n'.join(L) + '\n')
print('\n'.join(L))
