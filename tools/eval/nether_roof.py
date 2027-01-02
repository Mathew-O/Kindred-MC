"""Minutes under the Nether's roof with no pickaxe (F-25c4io, F-25c4ip), and what became of each pickaxe lost there.
nether_roof.py <run dir> <seeds,comma> [--json out.json]. Read from the console, by one fixed rule:
- In the Nether: from "steps through the portal from overworld" until the same line from the Nether, or a death.
- No pickaxe: from a line that says so ("none held", "no pickaxe", a step dug "by hand", the lesson "Stranded without a pickaxe") until a
  pickaxe is crafted or picked up. The moment one breaks is not logged, so the time before the next of these lines is missed.
- Under the roof: the player's last goal line stands at Y 116 or higher, the top dozen blocks below the bedrock.
Time in all three counts. A stay is such time without a break, and a long one is ten minutes or more.
- A lack is a stretch in the Nether with no pickaxe; it ends made, died, back (through the portal) or open (at the game's end).
- A stem trip is F-25c4io's own line, and it ends with that player's next "has its pickaxe" or "goes on without". A death from its
  beginning to 600 ticks after its end is counted with it. Each is listed, to be read by hand."""
import gzip, json, re, sys
from pathlib import Path
ROOF, LONG, AFTER = 116, 12000, 600
TICK = re.compile(r'thinking at tick (\d+)|\(tick (\d+)[,)]|asked again at tick (\d+)')
GOAL = re.compile(r'\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
GOT = re.compile(r'\]: (\w+) (?:native_craft COMPLETED \[Craft \w+ pickaxe\]|picked up \d+ minecraft:\w+_pickaxe)')
NONE = re.compile(r'\]: (\w+) (?:makes a pickaxe in the Nether: none held|F-25c6p4: .*: no pickaxe$|lesson: learned SPARE_PICKAXE)')
STEM = re.compile(r'\]: F-25c4io: (\w+) (goes for a stem|has its pickaxe|goes on without)')
MOVED = re.compile(r'\]: (\w+) (?:steps through the portal from (\w+)|(died at))')


def lines(folder):
    for name in ('console.txt', 'console.txt.gz', 'latest.log'):
        if (folder / name).exists():
            return (gzip.open if name.endswith('.gz') else open)(folder / name, 'rt', encoding='utf-8', errors='replace')
    raise FileNotFoundError(f'no console in {folder}')


def read(text, total, players):
    """Per player: ticks in the Nether, without a pickaxe there, of it under the roof, stays, lacks by end, stem trips."""
    st = {p: dict(nether=0, lack=0, roof=0, stays=[], lacks=dict(made=0, died=0, back=0, open=0), trips=[], inn=False, none=False, y=0, since=0, stay=0) for p in players}
    cur = 0

    def spend(s):
        gone, s['since'] = cur - s['since'], cur
        if not s['inn']:
            return
        s['nether'] += gone
        if s['none']:
            s['lack'] += gone
            if s['y'] >= ROOF:
                s['roof'] += gone
                s['stay'] += gone

    def leave(s):
        if s['stay']:
            s['stays'].append(s['stay'])
        s['stay'] = 0

    def over(s, how):
        if s['inn'] and s['none']:
            s['lacks'][how] += 1
        leave(s)

    for line in text:
        m = TICK.search(line)
        if m:
            cur = min(total, max(cur, int(next(g for g in m.groups() if g))))
        if (m := GOAL.search(line)) and m[1] in st:
            s = st[m[1]]
            spend(s)
            s['y'] = int(m[3])
            if 'by hand' in m[5]:
                s['none'] = True
            if s['y'] < ROOF:
                leave(s)
        elif (m := GOT.search(line)) and m[1] in st:
            s = st[m[1]]
            spend(s)
            over(s, 'made')
            s['none'] = False
        elif (m := NONE.search(line)) and m[1] in st:
            spend(st[m[1]])
            st[m[1]]['none'] = True
        elif (m := STEM.search(line)) and m[1] in st:
            trips = st[m[1]]['trips']
            if m[2] == 'goes for a stem':
                trips.append(dict(at=cur, end=None, how='open', died=None))
            elif trips and trips[-1]['end'] is None:
                trips[-1].update(end=cur, how='made' if m[2] == 'has its pickaxe' else 'without')
        elif (m := MOVED.search(line)) and m[1] in st:
            s = st[m[1]]
            spend(s)
            if m[3]:
                over(s, 'died')
                s.update(inn=False, none=True)
                if s['trips'] and (s['trips'][-1]['end'] is None or cur - s['trips'][-1]['end'] <= AFTER):
                    last = s['trips'][-1]
                    last['died'] = cur
                    if last['end'] is None:
                        last.update(end=cur, how='died')
            else:
                if m[2] != 'overworld':
                    over(s, 'back')
                s['inn'] = m[2] == 'overworld'
    cur = total
    for s in st.values():
        spend(s)
        over(s, 'open')
    return {p: {k: s[k] for k in ('nether', 'lack', 'roof', 'stays', 'lacks', 'trips')} for p, s in st.items()}


def main(argv):
    run, out = Path(argv[1]), {}
    print('| Seed | Player | In the Nether | No pickaxe there | of it under the roof | Stays of ten minutes | Lacks: made / died / back / open | Stem trips: made / without / died |')
    print('| --- | --- | --- | --- | --- | --- | --- | --- |')
    for seed in argv[2].split(','):
        result = json.loads((run / seed / 'eval-result.json').read_text(encoding='utf-8'))
        with lines(run / seed) as text:
            out[seed] = read(text, result['ticksRun'], result['players'])
        for p, s in out[seed].items():
            if s['nether']:
                print('| %s | %s | %.1f | %.1f | **%.1f** | %s | %s | %s |' % (seed, p, s['nether'] / 1200, s['lack'] / 1200, s['roof'] / 1200,
                      ', '.join('%.1f' % (t / 1200) for t in s['stays'] if t >= LONG) or '-', ' / '.join(str(s['lacks'][k]) for k in ('made', 'died', 'back', 'open')),
                      ' / '.join(str(sum(t['how'] == k for t in s['trips'])) for k in ('made', 'without', 'died'))))
    every = [s for g in out.values() for s in g.values()]
    print('all: %d player-games, %d in the Nether; %.1f minutes there with no pickaxe, %.1f under the roof, %d with a long stay; deaths by a stem trip %d of %d' % (
        len(every), sum(s['nether'] > 0 for s in every), sum(s['lack'] for s in every) / 1200, sum(s['roof'] for s in every) / 1200,
        sum(any(t >= LONG for t in s['stays']) for s in every), sum(t['died'] is not None for s in every for t in s['trips']), sum(len(s['trips']) for s in every)))
    if '--json' in argv:
        Path(argv[argv.index('--json') + 1]).write_text(json.dumps(out, indent=1), encoding='utf-8')


if __name__ == '__main__':
    main(sys.argv)
