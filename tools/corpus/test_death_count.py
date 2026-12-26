"""The gate death counter (F-27a8): a scene's death counted by what died in the run, as well as by its recording."""
import io
import os
import sys
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import death_count  # noqa: E402

XML = """<?xml version="1.0"?>
<testsuite>
  <testcase classname="kindred_corpus:corpus/a" name="corpus.scene-a"><failure message="(100, -60, 200) Replay 1: died again, as it did (Kindred fell from a high place)"/></testcase>
  <testcase classname="kindred_corpus:corpus/b" name="corpus.scene-b"><failure message="(100, -60, 336) Replay 1: died again, as it did (Sol was slain by Zombie)"/></testcase>
  <testcase classname="kindred_corpus:corpus/c" name="corpus.scene-c"><failure message="(100, -60, 472) Replay 1: died again, as it did (Echo tried to swim in lava)"/></testcase>
  <testcase classname="kindred_corpus:corpus/d" name="corpus.scene-d"><failure message="(100, -60, 608) Replay 1: died again, as it did (no progress for 1200 ticks)"/></testcase>
  <testcase classname="kindred_corpus:corpus/e" name="corpus.scene-e"/>
</testsuite>
"""

LOG = [
    "[10:00:00] [Server thread/INFO] (Kindred) Corpus scene scene-a placed at 100, -60, 200",
    "[10:00:00] [Server thread/INFO] (Kindred) Corpus scene scene-b placed at 100, -60, 336",
    "[10:00:00] [Server thread/INFO] (Kindred) Corpus scene scene-c placed at 100, -60, 472",
    "[10:00:01] [Server thread/INFO] (Minecraft) Ra_1[Kindred native player] logged in with entity id 1 at (116.5, -51.0, 216.5)",
    "[10:00:01] [Server thread/INFO] (Minecraft) Rb_1[Kindred native player] logged in with entity id 2 at (116.5, -51.0, 352.5)",
    "[10:00:01] [Server thread/INFO] (Minecraft) Rc_1[Kindred native player] logged in with entity id 3 at (116.5, -51.0, 488.5)",
    # scene-a recorded a fall, and in this run was slain by a zombie: actual zombie.
    "[10:00:05] [Server thread/INFO] (Kindred) Ra_1 died at 101, -49, 201: Ra_1 was slain by Zombie (tick 100, day)",
    # scene-b died twice: counted once, by its first death (a creeper), its two deaths listed.
    "[10:00:06] [Server thread/INFO] (Kindred) Rb_1 died at 101, -49, 337: Rb_1 was blown up by Creeper (tick 120, day)",
    "[10:00:09] [Server thread/INFO] (Kindred) Rb_1 died at 101, -49, 337: Rb_1 was slain by Zombie (tick 180, day)",
    # scene-c has no death line: no death, listed.
]


class DeathCount(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()
        self.xml = os.path.join(self.dir, "results-1.xml")
        with open(self.xml, "w", encoding="utf-8") as f:
            f.write(XML)

    def test_the_replays_own_cause_before_it_leaves_the_recorded_one_as_it_was(self):
        before = death_count.count(self.xml)
        with open(self.xml, "w", encoding="utf-8") as f:
            f.write(XML.replace("Replay 1: died", "Replay 1: Ra_1 was slain by Zombie (again); died"))
        self.assertEqual(before, death_count.count(self.xml))

    def test_recorded_counts_the_recordings_and_leaves_out_no_progress(self):
        self.assertEqual({"fall": 1, "zombie": 1, "lava": 1}, dict(death_count.count(self.xml)))

    def test_actual_counts_the_death_in_the_run_first_death_once_and_none_without_a_line(self):
        kinds, rows = death_count.actual(self.xml, LOG)
        self.assertEqual({"zombie": 1, "creeper": 1}, dict(kinds))
        by = {scene: (death, n) for scene, _, death, n in rows}
        self.assertEqual(("Ra_1 was slain by Zombie", 1), by["scene-a"])
        self.assertEqual(("Rb_1 was blown up by Creeper", 2), by["scene-b"])
        self.assertEqual((None, 0), by["scene-c"])

    def test_a_player_is_its_scenes_only_after_it_is_placed_and_near_it(self):
        log = ["[10:00:00] [Server thread/INFO] (Minecraft) Rx_1[Kindred native player] logged in with entity id 9 at (116.5, -51.0, 216.5)",
               "[10:00:00] [Server thread/INFO] (Kindred) Rx_1 died at 101, -49, 201: Rx_1 fell from a high place (tick 1, day)",
               "[10:00:01] [Server thread/INFO] (Kindred) Corpus scene scene-a placed at 100, -60, 200",
               "[10:00:02] [Server thread/INFO] (Minecraft) Rfar_1[Kindred native player] logged in with entity id 4 at (900.5, -51.0, 216.5)",
               "[10:00:03] [Server thread/INFO] (Kindred) Rfar_1 died at 901, -49, 201: Rfar_1 was shot by Skeleton (tick 2, day)"]
        _, rows = death_count.actual(self.xml, log)
        self.assertEqual((None, 0), {s: (d, n) for s, _, d, n in rows}["scene-a"])

    def test_a_login_far_out_in_e_notation_is_read(self):
        xml = os.path.join(self.dir, "far.xml")
        with open(xml, "w", encoding="utf-8") as f:
            f.write('<testsuite><testcase name="corpus.far"><failure message="(11440348, -60, 5015125) Replay 1: died again, as it did '
                    '(Echo was slain by Zombie)"/></testcase></testsuite>')
        log = ["[10:41:10] [Server thread/INFO] (Kindred) Corpus scene far placed at 11440348, -60, 5015125",
               "[10:41:10] [Server thread/INFO] (Minecraft) R4fb165d_1[Kindred native player] logged in with entity id 227 at (1.14403635E7, -51.0, 5015141.5)",
               "[10:41:12] [Server thread/INFO] (Kindred) R4fb165d_1 died at 11440364, -52, 5015140: R4fb165d_1 was slain by Zombie (tick 3923, night)"]
        kinds, _ = death_count.actual(xml, log)
        self.assertEqual({"zombie": 1}, dict(kinds))

    def test_the_log_beside_the_xml_is_read_and_the_report_lists_both(self):
        with open(os.path.join(self.dir, "results-1.log"), "w", encoding="utf-8") as f:
            f.write("\n".join(LOG) + "\n")
        out = io.StringIO()
        death_count.report([self.xml], out)
        text = out.getvalue()
        self.assertIn("recorded total 3", text)
        self.assertIn("actual total 2", text)
        self.assertIn("no death: results-1.xml scene-c (recorded lava", text)
        self.assertIn("differs: results-1.xml scene-a recorded fall", text)
        self.assertIn("died 2 times", text)

    def test_no_log_means_no_actual_count(self):
        out = io.StringIO()
        death_count.report([self.xml], out)
        self.assertNotIn("actual total", out.getvalue())
        self.assertIn("fall\t1\t-", out.getvalue())

    def test_a_wardens_sonic_boom_is_a_warden_death(self):
        # The line as gate run 51039926670 (run 3) logged it: it names no warden, and it was counted other (F-27a10).
        self.assertEqual(death_count.kind("Rf7435a6_1 was obliterated by a sonically-charged shriek"), "warden")
        self.assertEqual(death_count.kind("Rf7435a6_1 was slain by Warden"), "warden")
        # Husk and bogged stay as the counter has them: other (remapping them is its own decision).
        self.assertEqual(death_count.kind("R627ef30_1 was slain by Husk"), "other")
        self.assertEqual(death_count.kind("R3c6bbb7_1 was shot by Bogged"), "other")

    def test_the_nethers_deaths_have_their_own_kinds(self):
        # Messages from the corpus's and the gates' own deaths, and vanilla's own wording for the rest (en_us.json, 1.21.1).
        for message, kind in {
            "Sol was slain by Piglin": "piglin", "Sol was shot by Piglin": "piglin", "Sol was slain by Piglin Brute": "piglin",
            "Sol was slain by Zombified Piglin": "zombified piglin", "Sol was slain by Hoglin": "hoglin", "Sol was slain by Zoglin": "hoglin",
            "Sol was slain by Magma Cube": "magma cube", "Sol was slain by Slime": "slime",
            "Sol was slain by Wither Skeleton": "wither", "Sol withered away while fighting Wither Skeleton": "wither",
            "Sol withered away": "wither", "Sol was shot by a skull from Wither": "wither", "Sol was shot by Skeleton": "skeleton",
            "Sol burned to death": "fire", "Sol was burned to a crisp while fighting Blaze": "fire", "Sol was fireballed by Blaze": "fire",
            "Sol went up in flames": "fire", "Sol was fireballed by Ghast": "fire", "Sol was slain by Blaze": "fire",
            "Sol was burned to a crisp while fighting Zombie": "zombie", "Sol was slain by Zombie Villager": "zombie",
            "Sol tried to swim in lava to escape Zombified Piglin": "lava", "Sol discovered the floor was lava": "lava",
            "Sol was slain by Husk": "other", "Sol was slain by Enderman": "other", "Sol was stung to death": "other",
        }.items():
            self.assertEqual(death_count.kind(message), kind, message)


    def test_the_water_and_the_mob_called_drowned_are_two_kinds(self):
        for message, kind in {
            "Sol drowned": "water", "Sol drowned while trying to escape Zombie": "zombie", "Sol drowned while trying to escape Drowned": "drowned",
            "Sol was slain by Drowned": "drowned", "Sol was impaled by Drowned": "drowned", "Sol walked into the danger zone due to Drowned": "drowned",
            "Sol hit the ground too hard while trying to escape Drowned": "drowned",
        }.items():
            self.assertEqual(death_count.kind(message), kind, message)


if __name__ == "__main__":
    unittest.main()
