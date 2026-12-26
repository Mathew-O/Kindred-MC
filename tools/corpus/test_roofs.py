"""roofs.py: which columns of a kept box get rock over them again, and the table kept beside the scenes (F-27a23)."""
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import roofs  # noqa: E402

SCENE = {"origin": [100, 0, 200], "size": [3, 4, 3], "at": [1.5, 1.0, 1.5]}
# Scenes whose player stands under a hole somebody dug through the box's top layer: whether it went on to the sky is not kept, so it stays open.
DUG_OVER = {"e40a16-922f4fd-202-echo-55002", "e40a20-79a9aad-404-kindred-123080", "e40a22-d2389c9-31102026-sol-17675"}
FLOOR = [(x, 0, z, "minecraft:stone") for x in range(3) for z in range(3)]


class Rock:
    """A world of rock at the given cells, by the box's own x, y and z."""

    def __init__(self, *cells):
        self.cells = set(cells)

    def rock(self, x, y, z):
        return (x - 100, y, z - 200) in self.cells


class Roofs(unittest.TestCase):
    def test_as_thick_as_the_rock_and_eight_at_most(self):
        world = Rock((1, 6, 1), (1, 9, 1), *((2, y, 2) for y in range(4, 40)))
        self.assertEqual(roofs.roof(SCENE, FLOOR, world), ["000", "020", "008"])

    def test_the_open_sky_over_the_player_gets_none(self):
        self.assertIsNone(roofs.roof(SCENE, FLOOR, Rock((2, 6, 2))))

    def test_rock_over_the_player_in_the_box_gets_none(self):
        self.assertIsNone(roofs.roof(SCENE, FLOOR + [(1, 3, 1, "minecraft:stone")], Rock((1, 6, 1))))

    def test_a_column_somebody_dug_stays_open(self):
        world = Rock((1, 6, 1), (0, 3, 0), (0, 6, 0), (0, 3, 1), (0, 6, 1))
        self.assertEqual(roofs.roof(SCENE, FLOOR + [(0, 3, 1, "minecraft:deepslate")], world), ["010", "010", "000"])

    def test_water_and_leaves_are_no_rock(self):
        for name in ("water", "bubble_column", "oak_leaves", "cave_air", "cave_vines_plant"):
            self.assertTrue(roofs.OPEN.fullmatch("minecraft:" + name), name)
        for name in ("stone", "deepslate", "snow_block", "oak_log", "grass_block", "dripstone_block"):
            self.assertFalse(roofs.OPEN.fullmatch("minecraft:" + name), name)

    def test_the_table_kept_fits_its_scenes(self):
        table = json.loads((roofs.CORPUS / "roofs.json").read_text(encoding="utf-8"))
        self.assertTrue(table)
        for name, rows in table.items():
            scene = json.loads((roofs.CORPUS / "gametest/corpus" / f"{name}.json").read_text(encoding="utf-8"))
            self.assertEqual(scene["dimension"], "minecraft:overworld", name)
            self.assertEqual([len(rows), {len(r) for r in rows}], [scene["size"][0], {scene["size"][2]}], name)
            self.assertLessEqual(set("".join(rows)), set("012345678"), name)
            x, _, z = (int(v // 1) for v in scene["at"])
            if name not in DUG_OVER:
                self.assertGreater(rows[x][z], "0", name)


if __name__ == "__main__":
    unittest.main()
