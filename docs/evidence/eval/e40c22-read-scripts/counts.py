"""Deaths, player hours, trips and stage reached of a run: counts.py RUN      RUN holds SEED/console.txt and eval-result.json. Read only, stdlib."""
import collections, json, re, statistics, sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'nether-company'))
import company  # noqa: E402

SEEDS = '101 202 20261030 303 31102026 404 505 606 707 8675309'.split()


def main():
    run = sys.argv[1]
    causes, rates, iron, lit = collections.Counter(), [], [], 0
    for seed in SEEDS:
        result = json.loads(Path(run, seed, 'eval-result.json').read_text(encoding='utf-8'))
        stages, deaths = collections.defaultdict(list), 0
        for p in result['players'].values():
            assert not p.get('deathsNotListed')
            for name, tick in p['stages'].items():
                stages[name].append(round(tick / 1200, 1))
            for d in p['deaths']:
                deaths += 1
                causes[d['dimension'].split(':')[1], re.sub(r'^\w+ | whilst .*| to escape .*', '', d['cause'])] += 1
        rates.append(deaths / 4)
        iron.append(min(stages['iron_pickaxe']))
        lit += 'portal_lit' in stages
        print(seed, 'deaths', deaths, {k: (len(v), min(v)) for k, v in sorted(stages.items(), key=lambda x: min(x[1]))})
    print('median deaths a game hour', statistics.median(rates), '| median first iron pickaxe, min', statistics.median(iron), '| portals lit', lit)
    for key, n in sorted(causes.items(), key=lambda x: (x[0][0], -x[1])):
        print('%3d %s %s' % (n, *key))
    games = company.games([run])
    print('player hours', {k: round(sum(g.hours[k] for g in games) / company.HOUR, 2) for k in games[0].hours})
    trips = [t for g in games for t in g.trips]
    print('trips in', len(trips), dict(collections.Counter(t['ended'] for t in trips)))


if __name__ == '__main__':
    main()
