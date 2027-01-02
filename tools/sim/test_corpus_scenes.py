import gzip
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parent))
import corpus_scenes as cs


class CorpusScenesTest(unittest.TestCase):
    def _make_repo(self, root: Path, baseline_obj, scene_obj, snbt_text=None):
        corpus_dir = root / "companion-server-adapter/src/corpus"
        meta_dir = corpus_dir / "resources/data/kindred_corpus/gametest/corpus"
        struct_dir = corpus_dir / "structures"
        base_dir = root / "tools/corpus"
        meta_dir.mkdir(parents=True, exist_ok=True)
        struct_dir.mkdir(parents=True, exist_ok=True)
        base_dir.mkdir(parents=True, exist_ok=True)
        (base_dir / "baseline.json").write_text(json.dumps(baseline_obj), encoding="utf-8")
        sid = scene_obj["id"]
        (meta_dir / f"{sid}.json").write_text(json.dumps(scene_obj), encoding="utf-8")
        if snbt_text is not None:
            with gzip.open(struct_dir / f"{sid}.snbt.gz", "wt", encoding="utf-8") as fh:
                fh.write(snbt_text)

    def _sample_scene(self, sid="s1", kind="death", pass_rule=None):
        obj = {
            "id": sid,
            "kind": kind,
            "player": "Kindred",
            "goal": "NETHER_PORTAL",
            "origin": [0, 64, 0],
            "at": [1.5, 1.0, 1.5],
            "health": 20.0,
            "food": 20,
            "saturation": 5.0,
            "timeOfDay": 1000,
            "ticks": 1200,
            "inventory": [{"slot": 0, "stack": {"id": "minecraft:oak_log", "count": 4}}],
        }
        if pass_rule is not None:
            obj["pass"] = pass_rule
        return obj

    def test_preserves_exact_original_kind_and_baseline_rule_version(self):
        with tempfile.TemporaryDirectory() as td:
            root = Path(td) / "repo"
            out = Path(td) / "out"
            baseline = {
                "sha": "9dfe82cf",
                "runs": 6,
                "scenes": {"s-death": "fail", "s-spell": "pass", "s-respawn": "pass"},
            }
            snbt = 'size: [3, 3, 3]\ndata: [{pos: [1, 0, 1], state: "minecraft:stone"}]\n'
            self._make_repo(root, baseline, self._sample_scene("s-death", "death"), snbt)
            self._make_repo(
                root,
                baseline,
                self._sample_scene(
                    "s-spell",
                    "spell",
                    "out within 3600 ticks: moved more than 8 blocks, or its feet 3 or more blocks higher",
                ),
                snbt,
            )
            self._make_repo(
                root,
                baseline,
                self._sample_scene("s-respawn", "respawn", "alive at the end of 2400 ticks"),
                snbt,
            )
            manifest = cs.convert(root, out)
            self.assertEqual(manifest["loaded"], 3)
            self.assertEqual(manifest["baselineSha"], "9dfe82cf")
            self.assertEqual(manifest["baselineRuleVersion"], "pre_f27a21_f27a22")
            self.assertEqual(manifest["outcomes"], {"fail": 1, "pass": 2})
            self.assertEqual(manifest["kinds"], {"death": 1, "respawn": 1, "spell": 1})
            spell_text = (out / "s-spell.scene").read_text(encoding="utf-8")
            self.assertIn("kind spell\n", spell_text)
            self.assertIn("pass_rule spell_out_or_moved\n", spell_text)
            self.assertIn("baseline_rule_version pre_f27a21_f27a22\n", spell_text)
            self.assertIn("difficulty easy\n", spell_text)
            self.assertEqual(cs.block("minecraft:weeping_vines"), "AIR")
            self.assertEqual(cs.block("minecraft:nether_wart_block"), "STONE")
            self.assertEqual(cs.block("minecraft:cactus"), "CACTUS")
            self.assertEqual(cs.block("minecraft:spawner"), "SPAWNER")
            self.assertEqual(cs.block("minecraft:soul_sand"), "SOUL_SAND")
            self.assertEqual(cs.block("minecraft:chest"), "CHEST")
            self.assertEqual(cs.block("minecraft:white_bed[facing=north]"), "BED")
            self.assertEqual(cs.block("minecraft:fire"), "FIRE")
            self.assertEqual(cs.block("minecraft:soul_fire"), "SOUL_FIRE")
            self.assertEqual(cs.block("minecraft:big_dripleaf[tilt=none]"), "DRIPLEAF")
            self.assertEqual(cs.block("minecraft:oak_stairs[facing=east]"), "STAIR")
            self.assertEqual(cs.block("minecraft:oak_trapdoor[open=true]"), "TRAPDOOR")
            self.assertEqual(cs.block("minecraft:oak_door"), "DOOR")
            self.assertEqual(cs.block("minecraft:polished_tuff_slab[type=top]"), "SLAB")
            self.assertEqual(cs.block("minecraft:ladder[facing=east]"), "LADDER")
            self.assertEqual(cs.block("minecraft:trial_spawner"), "SPAWNER")
            self.assertEqual(cs.block("minecraft:red_candle[candles=3]"), "CANDLE")

    def test_rejects_malformed_baseline(self):
        with tempfile.TemporaryDirectory() as td:
            p = Path(td) / "baseline.json"
            p.write_text(json.dumps({"s1": "fail"}), encoding="utf-8")
            with self.assertRaises(ValueError):
                cs.load_baseline(p)
            p.write_text(json.dumps({"scenes": {"s1": "maybe"}}), encoding="utf-8")
            with self.assertRaises(ValueError):
                cs.load_baseline(p)

    def test_distinguishes_skip_reasons_and_single_scene_filter(self):
        with tempfile.TemporaryDirectory() as td:
            root = Path(td) / "repo"
            out = Path(td) / "out"
            baseline = {"sha": "abc", "runs": 1, "scenes": {}}
            self._make_repo(
                root,
                baseline,
                self._sample_scene("s-bad"),
                'size: [1, 1, 1]\ndata: [{pos: [0, 0, 0], state: "minecraft:unknown_mod_block"}]\n',
            )
            self._make_repo(root, baseline, self._sample_scene("s-noground"), None)
            staged = self._sample_scene("s-fixture")
            staged["fixture"] = "test"
            self._make_repo(root, baseline, staged, None)
            manifest = cs.convert(root, out)
            self.assertEqual(manifest["loaded"], 0)
            self.assertEqual(
                manifest["skipReasons"],
                {"no_ground": 1, "staged_fixture": 1, "unsupported_block": 1},
            )
            self.assertEqual(
                manifest["topUnsupportedBlocks"],
                [{"block": "minecraft:unknown_mod_block", "count": 1}],
            )
            single = cs.convert(root, Path(td) / "single", only=["s-noground"])
            self.assertEqual(single["totalInputs"], 1)
            self.assertEqual(single["skipReasons"], {"no_ground": 1})


class GroundTest(unittest.TestCase):
    def test_an_overworld_scene_stands_on_four_layers_of_stone_and_one_of_bedrock(self):
        lines = cs.ground({"dimension": "minecraft:overworld"}, 2, 3)
        self.assertEqual(5 * 2 * 3, len(lines))
        self.assertEqual({"STONE": 24, "BEDROCK": 6}, {b: sum(l.endswith(b) for l in lines) for b in ("STONE", "BEDROCK")})
        self.assertIn("block 1 -5 2 BEDROCK", lines)
        self.assertEqual([], cs.ground({"dimension": "minecraft:the_nether"}, 2, 3))


if __name__ == "__main__":
    unittest.main()
