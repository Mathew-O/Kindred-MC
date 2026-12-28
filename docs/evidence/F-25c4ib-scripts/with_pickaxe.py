"""F-25c4ie: stuck minutes by a wall of its own WITH a pickaxe: shut_in_minutes.py, its pickaxe question turned round. with_pickaxe.py GAMES BATCH [BATCH ...]"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'tools' / 'eval'))
import shut_in_minutes as shut

has = shut.pickaxe


def without(player):
    held = has(player)
    return lambda tick: not held(tick)


shut.pickaxe = without
rows = [(batch, *stay[:5], round(sum(stay[5]), 1)) for batch in sys.argv[2:] for folder in sorted((Path(sys.argv[1]) / batch).iterdir())
        if (folder / 'eval-result.json').exists() for stay in shut.game(folder)]
for row in sorted(rows, key=lambda r: -r[-1]):
    if row[-1] >= 4: print(*row)
print(len(rows), 'stays,', round(sum(r[-1] for r in rows), 1), 'stuck minutes')
