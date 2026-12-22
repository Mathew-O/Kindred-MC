"""Long stays the official stuck figure does not see: 20 minutes or more, one step 90% or more of the stay, and under a tenth of it official. frozen.py <stays.json> ..."""
import json, sys
for f in sys.argv[1:]:
    n = 0; t = 0
    for x in json.load(open(f)):
        off = x['spellMinutes'] + x['latchedMinutes'] ; st = x['steps'][0]
        if st[1] >= .9 and off < x['minutes'] / 10: n += 1; t += x['minutes']; print('  ', x['seed'], x['player'], x['start'], x['end'], round(x['minutes']), 'min, official', off, '|', st)
    print(f.split('/')[-1], n, 'stays', round(t), 'min')
