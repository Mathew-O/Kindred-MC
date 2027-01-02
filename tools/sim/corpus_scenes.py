#!/usr/bin/env python3
"""The failure corpus's replays as scenes the headless simulator can load (F-35f).

Reads the corpus (kindred_corpus/gametest/corpus/<id>.json, the ground round each in src/corpus/structures/<id>.snbt.gz,
and tools/corpus/baseline.json for the game's outcome) from a checkout or an archive of it, and writes one scene file for
each replay whose ground holds only blocks the simulator knows, in the simulator's own block and item names: the game's
ids stay here, never in the simulator. A scene is loadable when every block of its ground maps (the table below) and it is
a replay, not a staged fixture; the rest are listed with the first block that does not map. The hostile mobs captured with the ground come too, as the
simulator's zombie, skeleton, creeper and spider (a husk or a drowned as a zombie, a stray as a skeleton, a cave spider
as a spider). Python 3 standard library.

  tools/sim/corpus_scenes.py <corpus root> <out folder> [--baseline <path>] [--scene <id>]...
  (<corpus root> holds companion-server-adapter/src/corpus and tools/corpus, e.g. `git archive origin/main ...` unpacked)

The mapping, by what each block is to a walk, a dig and a look:
  STONE   stone, its varieties and deepslate, and the ores the simulator has none of (copper, gold, lapis, redstone,
          emerald), which a player there mines as rock; tuff, calcite, basalt, dripstone, amethyst, sculk and infested stone
  COBBLE  cobblestone, mossy and cobbled deepslate; DIRT dirt, coarse dirt, podzol, rooted dirt, moss, clay, mud;
  GRASS   grass block; SAND sand, red sand; GRAVEL; LOG every log and wood; LEAVES every leaves, and azaleas (a bush the
          height of a block); PLANKS every planks; WATER water, bubble columns and the plants that grow under it; LAVA;
  COAL_ORE, IRON_ORE, DIAMOND_ORE with their deepslate forms; BEDROCK; OBSIDIAN; TABLE crafting table; FURNACE;
  TORCH torch and wall torch; AIR air and every plant or layer with no collision box (grass, ferns, flowers, vines,
          lichen, moss carpet, one layer of snow, rails, mushrooms, sugar cane, dead bushes, sculk veins).
"""
import argparse
from collections import Counter
import gzip
import json
import re
import sys
from pathlib import Path

VALID_OUTCOMES = {"pass", "fail", "intermittent"}

DIRECT = {
    "stone": "STONE", "granite": "STONE", "diorite": "STONE", "andesite": "STONE", "deepslate": "STONE", "tuff": "STONE",
    "calcite": "STONE", "smooth_basalt": "STONE", "dripstone_block": "STONE", "amethyst_block": "STONE", "budding_amethyst": "STONE",
    "sculk": "STONE", "infested_stone": "STONE", "infested_deepslate": "STONE", "polished_granite": "STONE",
    "polished_diorite": "STONE", "polished_andesite": "STONE", "sandstone": "STONE", "raw_iron_block": "STONE", "raw_copper_block": "STONE",
    "copper_ore": "STONE", "deepslate_copper_ore": "STONE", "gold_ore": "STONE", "deepslate_gold_ore": "STONE",
    "lapis_ore": "STONE", "deepslate_lapis_ore": "STONE", "redstone_ore": "STONE", "deepslate_redstone_ore": "STONE",
    "emerald_ore": "STONE", "deepslate_emerald_ore": "STONE",
    "cobblestone": "COBBLE", "mossy_cobblestone": "COBBLE", "cobbled_deepslate": "COBBLE",
    "dirt": "DIRT", "coarse_dirt": "DIRT", "podzol": "DIRT", "rooted_dirt": "DIRT", "moss_block": "DIRT", "clay": "DIRT", "mud": "DIRT",
    "grass_block": "GRASS", "sand": "SAND", "red_sand": "SAND", "gravel": "GRAVEL",
    "water": "WATER", "bubble_column": "WATER", "seagrass": "WATER", "tall_seagrass": "WATER", "kelp": "WATER", "kelp_plant": "WATER",
    "lava": "LAVA", "coal_ore": "COAL_ORE", "deepslate_coal_ore": "COAL_ORE", "iron_ore": "IRON_ORE", "deepslate_iron_ore": "IRON_ORE",
    "diamond_ore": "DIAMOND_ORE", "deepslate_diamond_ore": "DIAMOND_ORE", "bedrock": "BEDROCK", "obsidian": "OBSIDIAN",
    "crafting_table": "TABLE", "furnace": "FURNACE", "torch": "TORCH", "wall_torch": "TORCH",
    "azalea": "LEAVES", "flowering_azalea": "LEAVES",
    "magma_block": "MAGMA", "bamboo": "BAMBOO", "chain": "CHAIN", "pointed_dripstone": "DRIPSTONE",
    "cactus": "CACTUS", "spawner": "SPAWNER", "chest": "CHEST",
    "fire": "FIRE", "soul_fire": "SOUL_FIRE", "soul_sand": "SOUL_SAND",
    "cocoa": "COCOA", "big_dripleaf": "DRIPLEAF", "big_dripleaf_stem": "DRIPLEAF",
    "amethyst_cluster": "AMETHYST", "large_amethyst_bud": "AMETHYST",
    "medium_amethyst_bud": "AMETHYST", "small_amethyst_bud": "AMETHYST",
    "sculk_sensor": "SCULK", "calibrated_sculk_sensor": "SCULK", "sculk_shrieker": "SCULK",
    "ladder": "LADDER", "candle": "CANDLE", "flower_pot": "POT", "decorated_pot": "POT",
    "trial_spawner": "SPAWNER", "barrel": "TABLE", "vault": "STONE",
    "chiseled_tuff_bricks": "STONE",
    "netherrack": "NETHERRACK", "basalt": "BASALT",
    "cobweb": "COBWEB", "melon": "MELON", "blackstone": "BLACKSTONE", "nether_quartz_ore": "QUARTZ_ORE", "ice": "ICE",
    "nether_gold_ore": "STONE", "nether_bricks": "STONE",
    "crimson_nylium": "STONE", "warped_nylium": "STONE", "ancient_debris": "STONE", "glowstone": "ICE",
    "nether_wart_block": "STONE", "warped_wart_block": "STONE", "tuff_bricks": "STONE",
    "soul_soil": "DIRT", "shroomlight": "ICE",
    "bone_block": "STONE", "chiseled_tuff": "STONE", "polished_tuff": "STONE",
    "waxed_copper_block": "STONE", "waxed_cut_copper": "STONE", "waxed_oxidized_copper": "STONE",
    "waxed_chiseled_copper": "STONE", "waxed_oxidized_cut_copper": "STONE",
    "red_glazed_terracotta": "STONE", "dispenser": "STONE",
    "air": "AIR", "cave_air": "AIR", "short_grass": "AIR", "tall_grass": "AIR", "fern": "AIR", "large_fern": "AIR",
    "glow_lichen": "AIR", "vine": "AIR", "cave_vines": "AIR", "cave_vines_plant": "AIR", "moss_carpet": "AIR", "rail": "AIR",
    "brown_mushroom": "AIR", "red_mushroom": "AIR", "sugar_cane": "AIR", "dead_bush": "AIR", "sculk_vein": "AIR",
    "dandelion": "AIR", "poppy": "AIR", "cornflower": "AIR", "oxeye_daisy": "AIR", "lilac": "AIR", "azure_bluet": "AIR",
    "allium": "AIR", "blue_orchid": "AIR", "rose_bush": "AIR", "peony": "AIR", "sunflower": "AIR", "lily_of_the_valley": "AIR",
    "orange_tulip": "AIR", "red_tulip": "AIR", "white_tulip": "AIR", "pink_tulip": "AIR", "sweet_berry_bush": "AIR",
    "hanging_roots": "AIR", "spore_blossom": "AIR", "small_dripleaf": "AIR",
    "crimson_roots": "AIR", "warped_roots": "AIR",
    "crimson_fungus": "AIR", "warped_fungus": "AIR", "nether_sprouts": "AIR",
    "weeping_vines": "AIR", "weeping_vines_plant": "AIR",
    "twisting_vines": "AIR", "twisting_vines_plant": "AIR",
    "nether_wart": "AIR", "nether_portal": "AIR",
}


def load_baseline(path):
    """Load and validate tools/corpus/baseline.json. Fails visibly on malformed input."""
    raw = json.loads(Path(path).read_text(encoding="utf-8"))
    if not isinstance(raw, dict):
        raise ValueError(f"Malformed baseline {path}: expected JSON object")
    scenes = raw.get("scenes")
    if not isinstance(scenes, dict):
        raise ValueError(f"Malformed baseline {path}: missing object field 'scenes'")
    for sid, label in scenes.items():
        if not isinstance(sid, str) or label not in VALID_OUTCOMES:
            raise ValueError(f"Malformed baseline {path}: invalid outcome {label!r} for {sid!r}")
    sha = raw.get("sha")
    if sha is not None and not isinstance(sha, str):
        raise ValueError(f"Malformed baseline {path}: invalid 'sha'")
    runs = raw.get("runs")
    if runs is not None and (isinstance(runs, bool) or not isinstance(runs, int)):
        raise ValueError(f"Malformed baseline {path}: invalid 'runs'")
    return {"sha": sha or "unknown", "runs": runs, "scenes": dict(scenes)}


def scene_kind(data):
    """Preserve the exact original corpus JSON `kind` field (never collapse spell into stuck)."""
    kind = data.get("kind")
    if isinstance(kind, str) and kind:
        return kind
    return "unknown"


def pass_rule(data):
    """Classify the recorded `pass` descriptor verbatim without rewriting the scene kind."""
    text = (data.get("pass") or "").lower()
    if not text:
        return "none"
    if "its goal gains" in text:
        return "spell_out_or_gain"
    if "moved more than 8" in text:
        return "spell_out_or_moved"
    if "alive at the end" in text:
        return "alive_at_end"
    return "other"


# The layers of stone the native replay stands an Overworld scene on, bedrock under them.
GROUND_LAYERS = 4


def ground(data, width, depth):
    """The ground the native replay puts under an Overworld scene: stone in the gap the test framework leaves (F-27a10), and the
    test world's own below it. Without it a scene stood on nothing: a log whose foot was cut off by the box was no tree's, and
    a player digging down fell out of the world."""
    if data.get("dimension", "minecraft:overworld") != "minecraft:overworld":
        return []
    return ["block %d %d %d %s" % (x, -down, z, "BEDROCK" if down > GROUND_LAYERS else "STONE")
            for down in range(1, GROUND_LAYERS + 2) for x in range(width) for z in range(depth)]


def baseline_rule_version(sha):
    """Tag historical baseline replay-rule era explicitly so comparisons stay version-aware."""
    if sha in ("9dfe82cf", "8eed834e"):
        return "pre_f27a21_f27a22"
    if sha == "a7ef2cc3d":
        return "f27a21_f27a22"
    return "unknown"


def block(state):
    """The simulator's block for a game block state, or None for one it does not know."""
    name = state.split("[")[0].split("{")[0].removeprefix("minecraft:")
    if name.endswith("_log") or name.endswith("_wood") or name.endswith("_stem") and name != "big_dripleaf_stem":
        return "LOG"
    if name.endswith("_leaves"):
        return "LEAVES"
    if name.endswith("_planks"):
        return "PLANKS"
    if name.endswith("_fence"):
        return "FENCE"
    if name.endswith("_stairs"):
        return "STAIR"
    if name.endswith("_trapdoor"):
        return "TRAPDOOR"
    if name.endswith("_bed"):
        return "BED"
    if name.endswith("_slab"):
        return "SLAB"
    if name.endswith("_door"):
        return "DOOR"
    if name.endswith("_button"):
        return "AIR"
    if name.endswith("candle"):
        return "CANDLE"
    if name.startswith("potted_"):
        return "POT"
    if name.endswith("_bulb"):
        return "STONE"
    if name.endswith("_grate"):
        return "ICE"
    if name == "snow":
        layers = re.search(r"layers[=:](\d+)", state)
        return "AIR" if layers is None or layers.group(1) == "1" else None
    return DIRECT.get(name)


MOBS = {"zombie": "zombie", "husk": "zombie", "drowned": "drowned", "zombie_villager": "zombie", "skeleton": "skeleton",
        "stray": "skeleton", "creeper": "creeper", "spider": "spider", "cave_spider": "spider", "hoglin": "hoglin"}
ENTITY = re.compile(r'\{blockPos: \[[^\]]*\], pos: \[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\], nbt: (.*)$')


def mobs(text):
    """The hostile mobs in the ground's entities, as the simulator's kinds, with where they stood and their health."""
    found = []
    start = text.find("entities: [")
    if start < 0:
        return found
    for line in text[start:].splitlines()[1:]:
        if line.startswith("]"):
            break
        m = ENTITY.match(line)
        if not m:
            continue
        nbt = m.group(4)
        # The entity's own id is its compound's last key, after anything it holds or wears.
        own = re.findall(r'id: "minecraft:([a-z_]+)"', nbt)
        kind = MOBS.get(own[-1]) if own else None
        if kind is None or kind == "hoglin" and "IsBaby: 1b" in nbt:
            continue
        health = re.search(r"\bHealth: ([\d.]+)f", nbt)
        # How long it is still alight, in ticks; -1 for a husk, which daylight never burns.
        fire = re.search(r"\bFire: (-?\d+)s", nbt)
        burn = -1 if own[-1] == "husk" else max(0, int(fire.group(1))) if fire else 0
        found.append("mob %s %s %s %s %s %d" % (kind, m.group(1), m.group(2), m.group(3), health.group(1) if health else "20", burn))
    return found


FOOD_RAW = {"porkchop", "beef", "chicken", "mutton", "rabbit", "cod", "salmon"}


def item(game_id):
    """The simulator's item for a game item, or None for one it has no use for."""
    name = game_id.removeprefix("minecraft:")
    if name.endswith("_log") or name.endswith("_wood"):
        return "log"
    if name.endswith("_planks"):
        return "planks"
    if name.endswith("_sapling"):
        return "sapling"
    if name in FOOD_RAW:
        return "raw_meat"
    if name.startswith("cooked_"):
        return "cooked_meat"
    if name in ("cobbled_deepslate", "granite", "diorite", "andesite", "tuff", "mossy_cobblestone", "cobblestone"):
        return "cobblestone"
    if name in ("dirt", "coarse_dirt", "sand", "gravel", "stick", "stone_sword", "crafting_table", "shield", "coal", "charcoal",
                "wooden_pickaxe", "stone_pickaxe", "iron_pickaxe", "diamond_pickaxe", "wooden_sword", "iron_sword", "wooden_axe",
                "stone_axe", "iron_chestplate", "flint", "iron_ingot", "bucket", "water_bucket", "lava_bucket", "furnace",
                "raw_iron", "torch", "flint_and_steel", "diamond", "obsidian", "bread"):
        return {"sand": "dirt", "charcoal": "coal"}.get(name, name)
    return None


def convert(root, out, baseline_path=None, only=None):
    root, out = Path(root), Path(out)
    corpus = root / "companion-server-adapter/src/corpus"
    baseline = load_baseline(baseline_path or (root / "tools/corpus/baseline.json"))
    labels = baseline["scenes"]
    out.mkdir(parents=True, exist_ok=True)
    loaded, skipped = [], []
    outcomes = Counter()
    kinds = Counter()
    skip_reasons = Counter()
    unsupported_blocks = Counter()
    dropped_items_total = 0
    wanted = set(only) if only else None

    for scene in sorted((corpus / "resources/data/kindred_corpus/gametest/corpus").glob("*.json")):
        sid = scene.stem
        if wanted is not None and sid not in wanted:
            continue
        data = json.loads(scene.read_text(encoding="utf-8"))
        if "fixture" in data:
            skipped.append((sid, "a staged fixture, not a replay"))
            skip_reasons["staged_fixture"] += 1
            continue
        structure = corpus / "structures" / (sid + ".snbt.gz")
        if not structure.exists():
            skipped.append((sid, "no ground captured"))
            skip_reasons["no_ground"] += 1
            continue
        with gzip.open(structure, "rt", encoding="utf-8") as fh:
            text = fh.read()
        cells, unknown = [], None
        for m in re.finditer(r'\{pos: \[(-?\d+), (-?\d+), (-?\d+)\], state: "([^"]+)"', text):
            b = block(m.group(4))
            if b is None:
                unknown = m.group(4)
                break
            if b != "AIR":
                cells.append("block %s %s %s %s" % (m.group(1), m.group(2), m.group(3), b))
        if unknown is not None:
            skipped.append((sid, "holds " + unknown))
            skip_reasons["unsupported_block"] += 1
            unsupported_blocks[unknown.split("[")[0].split("{")[0]] += 1
            continue
        size = re.search(r"size: \[(\d+), (\d+), (\d+)\]", text)
        if size is None:
            skipped.append((sid, "missing structure size"))
            skip_reasons["invalid_structure"] += 1
            continue
        outcome = labels.get(sid, "unknown")
        kind = scene_kind(data)
        prule = pass_rule(data)
        outcomes[outcome] += 1
        kinds[kind] += 1
        lines = [
            "id " + sid,
            "name " + data["player"],
            "outcome " + outcome,
            "kind " + kind,
            "pass_rule " + prule,
            "baseline_sha " + baseline["sha"],
            "baseline_rule_version " + baseline_rule_version(baseline["sha"]),
            "goal " + data.get("goal", "NONE"),
            "size %s %s %s" % size.groups(),
            "origin %d %d %d" % tuple(data["origin"]),
            "at %r %r %r" % tuple(data["at"]),
            "health %r" % data["health"],
            "food %d" % data["food"],
            "saturation %r" % data["saturation"],
            "air %d" % data.get("air", 300),
            "time %d" % data["timeOfDay"],
            "rain %d" % (2 if data.get("raining") and data.get("thundering") else 1 if data.get("raining") else 0),
            "ticks %d" % data.get("ticks", 1200),
            "difficulty " + data.get("difficulty", "easy"),
        ]
        dropped = 0
        for slot in data.get("inventory", []):
            name = item(slot["stack"]["id"])
            if name is None:
                dropped += 1
            else:
                lines.append("item %s %d" % (name, slot["stack"].get("count", 1)))
        dropped_items_total += dropped
        lines.append("dropped %d" % dropped)
        lines.extend(mobs(text))
        cells.extend(ground(data, int(size.group(1)), int(size.group(3))))
        (out / (sid + ".scene")).write_text("\n".join(lines + cells) + "\n", encoding="utf-8")
        loaded.append(sid)

    (out / "skipped.txt").write_text("".join("%s: %s\n" % s for s in skipped), encoding="utf-8")
    manifest = {
        "schemaVersion": 2,
        "baselineSha": baseline["sha"],
        "baselineRuleVersion": baseline_rule_version(baseline["sha"]),
        "baselineRuns": baseline["runs"],
        "totalInputs": len(loaded) + len(skipped),
        "loaded": len(loaded),
        "skipped": len(skipped),
        "skipReasons": dict(sorted(skip_reasons.items())),
        "outcomes": dict(sorted(outcomes.items())),
        "kinds": dict(sorted(kinds.items())),
        "droppedItemsTotal": dropped_items_total,
        "topUnsupportedBlocks": [
            {"block": name, "count": count} for name, count in unsupported_blocks.most_common(25)
        ],
    }
    (out / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return manifest


def main():
    parser = argparse.ArgumentParser(description="Convert corpus replays into simulator scenes (F-35f).")
    parser.add_argument("root", type=Path, help="Repository or corpus archive root")
    parser.add_argument("out", type=Path, help="Output directory for .scene files")
    parser.add_argument("--baseline", type=Path, default=None, help="Override tools/corpus/baseline.json")
    parser.add_argument("--scene", action="append", default=None, help="Convert only named scene ID(s)")
    args = parser.parse_args()
    manifest = convert(args.root, args.out, args.baseline, args.scene)
    print(
        "%d loadable, %d not (%s); baseline %s outcomes=%s kinds=%s"
        % (
            manifest["loaded"],
            manifest["skipped"],
            args.out / "skipped.txt",
            manifest["baselineSha"],
            manifest["outcomes"],
            manifest["kinds"],
        )
    )


if __name__ == "__main__":
    main()
