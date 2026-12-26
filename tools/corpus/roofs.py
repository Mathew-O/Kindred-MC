#!/usr/bin/env python3
"""The rock that stood over each Overworld scene's kept box, read from its world made again from its seed (F-27a23).

    python3 tools/corpus/roofs.py WORLDS [--structures DIR] [--check]

A kept box is 17 high. Where a cave is higher nothing is over the player in the replay, so it thinks itself under the open sky. WORLDS holds one
folder a seed, WORLDS/<seed>/world, made by a bare server of the pinned version with the chunks of that seed's boxes (docs/evidence/F-27a23.md).
DIR holds the unpacked structures (build/resources/corpus/... after processCorpusResources).

Written for the scenes with nothing over the player in the box and rock there in the world: for each column of the box (rows by x, a digit
for each z) how many layers of stone the replay sets on the box, as many as the world has rock over it, LAYERS at most. 0 where the world
is open to the sky, and where the box is open in its top layer but the world has rock in that very cell: somebody dug there.
--check changes nothing and fails when the table kept differs.
"""
import argparse
import gzip
import io
import json
import math
import re
import struct
import sys
import zlib
from pathlib import Path

CORPUS = Path(__file__).resolve().parents[2] / "companion-server-adapter/src/corpus/resources/data/kindred_corpus"
BUILT = Path(__file__).resolve().parents[2] / "companion-server-adapter/build/resources/corpus/data/kindred_corpus/gametest/structure/corpus"
LAYERS = 8
TOP = 200  # above any rock the seeds' worlds have over a scene
CELL = re.compile(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"{\[]+)')
OPEN = re.compile(r"minecraft:(air|cave_air|void_air|water|lava|short_grass|tall_grass|fern|large_fern|snow|torch|wall_torch|.*sapling|dandelion"
                  r"|poppy|vine|.*_leaves|glow_lichen|cave_vines.*|kelp.*|seagrass|tall_seagrass|bubble_column|dead_bush|.*mushroom|sugar_cane"
                  r"|fire|.*carpet|hanging_roots|spore_blossom|small_dripleaf|big_dripleaf.*|pointed_dripstone)")


def nbt(data):
    f = io.BytesIO(data)

    def number(kind):
        return struct.unpack(">" + kind, f.read(struct.calcsize(kind)))[0]

    def text():
        return f.read(number("H")).decode("utf8", "replace")

    def value(t):
        if t <= 6:
            return number(" bhiqfd"[t])
        if t == 7:
            return f.read(number("i"))
        if t == 8:
            return text()
        if t == 9:
            kind = number("b")
            return [value(kind) for _ in range(number("i"))]
        if t == 10:
            out = {}
            while kind := number("b"):
                name = text()
                out[name] = value(kind)
            return out
        n = number("i")
        return struct.unpack(">%d%s" % (n, "i" if t == 11 else "Q"), f.read(n * (4 if t == 11 else 8)))

    kind = number("b")
    text()
    return value(kind)


class World:
    def __init__(self, folder):
        self.folder, self.sections = folder, {}

    def load(self, cx, cz):
        region = (self.folder / "region" / f"r.{cx >> 5}.{cz >> 5}.mca").read_bytes()
        at = 4 * ((cx & 31) + (cz & 31) * 32)
        start = int.from_bytes(region[at:at + 3], "big") * 4096
        if not start:
            raise SystemExit(f"{self.folder}: chunk {cx} {cz} was never made")
        size, packed = struct.unpack(">I", region[start:start + 4])[0], region[start + 4]
        data = region[start + 5:start + 4 + size]
        chunk = nbt(zlib.decompress(data) if packed == 2 else gzip.decompress(data) if packed == 1 else data)
        if chunk["Status"] != "minecraft:full":
            raise SystemExit(f"{self.folder}: chunk {cx} {cz} is only {chunk['Status']}")
        made = {}
        for s in chunk["sections"]:
            if "block_states" in s:
                names = [p["Name"] for p in s["block_states"]["palette"]]
                made[s["Y"]] = names, s["block_states"].get("data"), max(4, math.ceil(math.log2(len(names))))
        self.sections[cx, cz] = made

    def rock(self, x, y, z):
        if (x >> 4, z >> 4) not in self.sections:
            self.load(x >> 4, z >> 4)
        section = self.sections[x >> 4, z >> 4].get(y >> 4)
        if section is None:
            return False
        names, data, bits = section
        i, per = (y & 15) << 8 | (z & 15) << 4 | (x & 15), 64 // bits
        name = names[data[i // per] >> bits * (i % per) & (1 << bits) - 1] if data else names[0]
        return not OPEN.fullmatch(name)


def roof(scene, cells, world):
    """The scene's rows, or None when it needs no roof."""
    (ox, oy, oz), (w, h, d) = scene["origin"], scene["size"]
    fx, fy, fz = (math.floor(v) for v in scene["at"])
    solid = {(x, y, z) for x, y, z, name in cells if not OPEN.fullmatch(name)}
    over = lambda x, z: sum(world.rock(ox + x, y, oz + z) for y in range(oy + h, TOP))
    if any((fx, y, fz) in solid for y in range(fy + 2, h)) or not over(fx, fz):
        return None
    dug = lambda x, z: (x, h - 1, z) not in solid and world.rock(ox + x, oy + h - 1, oz + z)
    return ["".join("0" if dug(x, z) else str(min(LAYERS, over(x, z))) for z in range(d)) for x in range(w)]


def main():
    args = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    args.add_argument("worlds", type=Path)
    args.add_argument("--structures", type=Path, default=BUILT)
    args.add_argument("--check", action="store_true")
    args = args.parse_args()
    seeds = {}
    for path in sorted((CORPUS / "gametest/corpus").glob("*.json")):
        scene = json.loads(path.read_text(encoding="utf-8"))
        if scene.get("dimension") == "minecraft:overworld" and "origin" in scene:
            seeds.setdefault(re.sub(r"-(kindred|sol|echo)-\d+$", "", path.stem).split("-")[-1], []).append((path.stem, scene))
    table, read = {}, 0
    for seed, scenes in seeds.items():
        world = World(args.worlds / seed / "world")
        for name, scene in scenes:
            text = (args.structures / f"{name}.snbt").read_text(encoding="utf-8")
            rows = roof(scene, [(int(x), int(y), int(z), s) for x, y, z, s in CELL.findall(text)], world)
            read += 1
            if rows:
                table[name] = rows
    out = "{\n" + ",\n".join(f"{json.dumps(n)}: {json.dumps(table[n])}" for n in sorted(table)) + "\n}\n"
    print(f"{read} Overworld scenes read, {len(table)} get a roof", file=sys.stderr)
    kept = CORPUS / "roofs.json"
    if args.check:
        sys.exit(0 if kept.exists() and kept.read_text(encoding="utf-8") == out else "roofs.json differs from what the worlds say")
    kept.write_text(out, encoding="utf-8")


if __name__ == "__main__":
    main()
