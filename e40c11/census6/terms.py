"""Latched minutes by the prepared() term that held each spell, as CENSUS 2 reads it from the spell's own step list
(prepared() = portalKnown && (pickaxes>=2 || spareGivenUp) && swordTier>=2 && !due(NETHER_TRIP); the food steps are
co-listed, not terms): spare = CRAFT "A spare pickaxe" listed; sword = CRAFT "A sword" listed; neither = the starving
early return cut the list (the term not shown). Food steps listed beside, counted apart as what it did meanwhile."""
import csv, sys
from collections import defaultdict
rows = list(csv.DictReader(open(sys.argv[1])))
def mins(m):
    if '-' in m: lo, hi = m.split('-'); return float(lo), float(hi)
    return float(m), float(m)
per = defaultdict(lambda: defaultdict(lambda: [0, 0.0, 0.0]))
food = defaultdict(lambda: defaultdict(lambda: [0, 0.0, 0.0]))
for r in rows:
    st = r['steps'].split(' || ')[0]
    spare, sword = 'CRAFT (A spare pickaxe)' in st, 'CRAFT (A sword)' in st
    term = 'spare and sword' if spare and sword else 'spare' if spare else 'sword' if sword else 'not shown (starving early return)'
    lo, hi = mins(r['minutes'])
    for key in (r['seed'], 'all'):
        c = per[key][term]; c[0] += 1; c[1] += lo; c[2] += hi
        for f in ('HUNT (Food before going through', 'HUNT (Out of food', 'SEEK_FOOD (Food before going through'):
            if f in st:
                c = food[key][f + ')']; c[0] += 1; c[1] += lo; c[2] += hi
fmt = lambda c: f"{c[0]} spells, {c[1]:.1f}" + ('' if abs(c[2] - c[1]) < 0.05 else f"-{c[2]:.1f}") + ' min'
for key in list(dict.fromkeys([r['seed'] for r in rows])) + ['all']:
    print(key, '| terms:', '; '.join(f'{t} {fmt(c)}' for t, c in sorted(per[key].items(), key=lambda kv: -kv[1][1])),
          '| co-listed food:', '; '.join(f'{t} {fmt(c)}' for t, c in food[key].items()) or 'none')
