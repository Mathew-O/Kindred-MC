"""Copies of one kept world that differ in what the players remember, and in nothing else (F-26h). Standard library only.

run.py --from-stage ... --memory-arm NAME=WHAT, once an arm; each world is then run --repeat times in every arm. WHAT is
  own:atlas     each player's atlas taken out of the copy and the same bytes put back
  empty:atlas   the same, an atlas with nothing in it put back
  FOLDER        a named set: its files, under memory/ or model-context/, in place of the copy's own of those names

Every arm of a batch writes the same files, or it is refused: a file only one arm writes would be a second difference. A file
named for a player the world does not have is refused too. The kept world is never touched, only the copy. Worlds of E-40's
reserved seeds and of E-73's held-out ones are refused. It changes files alone: what companions.sqlite holds stays.
"""
import hashlib
import json
from pathlib import Path
import re

RESERVED = {"174715391", "975300345", "1558755810"}
HELD_OUT = {"933229856", "280057326", "93594945", "2037265034", "1185900730"}
FOLDERS = ("memory", "model-context")
EMPTY = {"atlas": {"chunks": [], "danger": [], "shelters": [], "herds": []}}  # Atlas.Snapshot with no rows.
PLAYER = re.compile(r"([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})((?:\.[a-z]+)?\.json)")
RECALLS = re.compile(r"\]: \S+ recalls (\d+) sighting\(s\) its atlas kept from before this start")


def parse(given):
    """The arms by name, in order; ValueError for one that is not an arm."""
    arms = {}
    for text in given:
        name, _, what = text.partition("=")
        if not re.fullmatch(r"[a-z][a-z0-9]{0,15}", name) or not what or name in arms or re.fullmatch(r"r\d+", name):
            raise ValueError("a memory arm is NAME=WHAT, each name once: %r" % text)
        kind = re.fullmatch(r"(?:own|empty):(.*)", what)
        if kind and kind[1] not in EMPTY:
            raise ValueError("no such kind of memory: %r" % what)
        arms[name] = what
    return arms


def runs(seed, times, arms):
    """Each run's name with its arm, the arms in turn and turned about every other round, so none always comes first."""
    if not arms:
        return {"%s-r%d" % (seed, i): None for i in range(1, times + 1)}
    return {"%s-%s-r%d" % (seed, arm, i): arm for i in range(1, times + 1) for arm in (list(arms) if i % 2 else reversed(list(arms)))}


def files(what, kindred):
    """What an arm writes into a world's kindred folder: each file's path there, and its bytes."""
    kindred = Path(kindred)
    here = {m[1] for folder in FOLDERS for p in (kindred / folder).glob("*.json") if (m := PLAYER.fullmatch(p.name))}
    kind = re.fullmatch(r"(own|empty):(.*)", what)
    if kind:
        found = [p for p in sorted((kindred / "memory").glob("*.%s.json" % kind[2])) if PLAYER.fullmatch(p.name)]
        if not found:
            raise ValueError("the world has no %s to take out" % kind[2])
        return {"memory/" + p.name: p.read_bytes() if kind[1] == "own" else json.dumps(EMPTY[kind[2]]).encode() for p in found}
    out = {}
    for path in sorted(Path(what).rglob("*")):
        if path.is_dir() and not path.is_symlink():
            continue
        name = path.relative_to(what).as_posix()
        folder, _, leaf = name.partition("/")
        player = PLAYER.fullmatch(leaf)
        if path.is_symlink() or folder not in FOLDERS or not player:
            raise ValueError("not a player's memory file: %s" % name)
        if player[1] not in here:
            raise ValueError("a memory of a player this world does not have: %s" % name)
        json.loads(path.read_bytes())
        out[name] = path.read_bytes()
    if not out:
        raise ValueError("a memory set with no files: %s" % what)
    return out


def plan(seed, arms, kindred):
    """Each arm's files for one world, ValueError unless they may be compared; the world is only read."""
    if seed in RESERVED | HELD_OUT:
        raise ValueError("seed %s is reserved or held out: no memory arm is run on it" % seed)
    sets = {arm: files(what, kindred) for arm, what in arms.items()}
    if len({frozenset(s) for s in sets.values()}) > 1:
        raise ValueError("the arms do not write the same files")
    return sets


def said(arms, sets):
    """For build.json: each arm's source and its files' digests, a player's id left out."""
    return {arm: {"from": what if re.match(r"(?:own|empty):", what) else "set " + Path(what).name,
                  "files": [[PLAYER.sub(r"*\2", name), hashlib.sha256(data).hexdigest()] for name, data in sorted(sets[arm].items())]}
            for arm, what in arms.items()}


def put(written, kindred):
    """The copy's own files taken out, and the arm's put in their place."""
    for name, data in written.items():
        path = Path(kindred) / name
        path.unlink(missing_ok=True)
        path.parent.mkdir(exist_ok=True)
        path.write_bytes(data)


def recalled(console):
    """How many sightings the players said they recalled at the start: none in a cleared arm, or it was not cleared."""
    return sum(int(n) for n in RECALLS.findall(console))
