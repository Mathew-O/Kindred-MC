"""Stuck windows by what the player carried: picks.py RUN      RUN holds SEED/console.txt, eval-result.json, replays/. Read only, stdlib.

Windows are ../e40c15/causes.py's (official and missed minutes; circles and clock-not-running are not in them). Whether it had a
pickaxe is causes.py's own reading. Where it had none, the wood is read from the player's kept moment nearest the window (within 3,600
ticks of it, same seed). Classes:
  pickaxe            causes.py says it had one
  none, wood enough  no pickaxe; planks + 4*logs + sticks/2 >= 5 with a crafting table in the bag, >= 9 without one
  none, too little   no pickaxe and less wood than that
  unknown            no pickaxe, and no kept moment near enough to read the wood
A table standing nearby is not seen, so "too little" can hold a player that had a table at hand and 5 to 8 planks' worth."""
import collections, json, re, sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'e40c15'))
import causes as C  # noqa: E402


def kind(inventory):
    n = collections.Counter()
    for item in inventory:
        name, count = item['stack']['id'].split(':')[1], item['stack'].get('count', 1)
        if name.endswith('_pickaxe'):
            return 'pickaxe'
        if re.search(r'_(log|wood|stem|hyphae)$', name):
            n['wood'] += 4 * count
        elif name.endswith('_planks'):
            n['wood'] += count
        elif name == 'stick':
            n['wood'] += count / 2
        elif name == 'crafting_table':
            n['table'] += count
    return 'none, wood enough' if n['wood'] >= (5 if n['table'] else 9) else 'none, too little'


def main():
    run = Path(sys.argv[1])
    total, who = collections.Counter(), collections.defaultdict(collections.Counter)
    for seed in C.SEEDS:
        kept = collections.defaultdict(list)
        for path in (run / seed).glob('replays/*/*/replay.json'):
            moment = json.loads(path.read_text(encoding='utf-8'))
            kept[moment['player']].append((moment['tick'], kind(moment['inventory']), moment['dimension'].split(':')[1]))
        for _, player, a, b, minutes, what in C.read(run / seed):
            near = [(0 if a <= t <= b else min(abs(t - a), abs(t - b)), k, d) for t, k, d in kept[player]]
            gap, k, world = min(near, default=(10**9, '', ''))
            if gap > 3600:
                k, world = 'unknown', ''
            if '| pick True ' in what:
                k, world = 'pickaxe', ''
            elif k == 'pickaxe':
                k = 'unknown'
            total[k, world] += minutes
            who[k, world][seed + ' ' + player] += minutes
    print('all', round(sum(total.values()), 1))
    for key, minutes in sorted(total.items(), key=lambda x: -x[1]):
        print('%7.1f  %-18s %-11s %s' % (minutes, *key, ', '.join('%s %.0f' % x for x in who[key].most_common(6))))


if __name__ == '__main__':
    main()
