"""Deaths soon after a change's own log lines (F-27a12): whose line, how soon, and what is said when it has none."""
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import own_lines  # noqa: E402

AT = "[06:20:52] [Server thread/INFO] (Kindred) "
OWN = ["gives up its pit at"]


def died(name, tick):
    return f"{AT}{name} died at 1, 2, 3: {name} was slain by Spider (tick {tick}, night, under the sky)"


class Near(unittest.TestCase):
    def test_a_death_within_200_ticks_of_the_same_players_line_is_found(self):
        log = [AT + "F-1: Rabc1_1 gives up its pit at 1, 2, 3 (tick 1000)", died("Rabc1_1", 1199)]
        count, found = own_lines.near(log, OWN)
        self.assertEqual((count, [(f[0], f[3]) for f in found]), (1, [("Rabc1_1", 199)]))

    def test_later_or_another_players_is_not(self):
        log = [AT + "F-1: Rabc1_1 gives up its pit at 1, 2, 3 (tick 1000)", died("Rdef2_1", 1010), died("Rabc1_1", 1201)]
        self.assertEqual(own_lines.near(log, OWN), (1, []))

    def test_a_line_without_a_tick_is_placed_between_those_with_one(self):
        log = [AT + "x (tick 1000)", AT + "F-1: Rabc1_1 gives up its pit at 1, 2, 3", died("Rabc1_1", 1300)]
        self.assertEqual(own_lines.near(log, OWN)[1][0][3], 150)


SCENE = "e40c1-eed2dc5-101-sol-29848"


class Said(unittest.TestCase):
    def run_of(self, spiders, scene=SCENE):
        """One run: the scene's player dies 50 ticks after the change's line, and other scenes' players by spiders too."""
        name = own_lines.player(scene) + "_1"
        out = {scene: "spider", **{f"s{i}": "spider" for i in range(spiders - 1)}}
        return out, [AT + f"F-1: {name} gives up its pit at 1, 2, 3 (tick 1000)", died(name, 1050)]

    def test_no_line_of_its_own_is_not_checked_and_never_clear(self):
        said = own_lines.page([], [])
        self.assertIn("not checked", said)
        self.assertNotIn("clear", said)

    def test_a_line_never_printed_is_not_checked(self):
        self.assertIn("not checked", own_lines.page(OWN, [({SCENE: "spider"}, [died("Rabc1_1", 5)])]))

    WHOLE = ["(Minecraft) Running test batch 'a:0' (1 tests)...", "(Minecraft) All 1 required tests passed :)"]

    def test_each_text_is_counted_in_every_run_zeros_too(self):
        two = OWN + ["turns back at the door"]
        out, log = self.run_of(1)
        said = own_lines.page(two, [(out, log + self.WHOLE), ({SCENE: "pass"}, self.WHOLE)])
        self.assertIn("| gives up its pit at | 1 | 0 |", said)
        self.assertIn("| turns back at the door | 0 | 0 |", said)
        self.assertIn("(1 of 2 never)", said)

    def test_never_printed_at_all_the_zeros_are_still_shown(self):
        said = own_lines.page(OWN, [({SCENE: "pass"}, self.WHOLE)] * 6)
        self.assertIn("not checked", said)
        self.assertIn("| gives up its pit at | 0 | 0 | 0 | 0 | 0 | 0 |", said)

    def test_of_a_log_cut_short_or_empty_a_zero_is_not_said(self):
        said = own_lines.page(OWN, [({SCENE: "pass"}, self.WHOLE), ({SCENE: "pass"}, self.WHOLE[:1]), ({}, [])])
        self.assertIn("| gives up its pit at | 0 | not checked | not checked |", said)
        self.assertIn("| *Lines in the log* | 2 | 1, not whole | 0, not whole |", said)

    def test_what_a_cut_log_does_hold_is_counted(self):
        self.assertIn("| gives up its pit at | 1 |", own_lines.page(OWN, [self.run_of(1)]))

    def test_over_its_line_it_is_sent_with_all_a_reader_needs(self):
        line = own_lines.OVER["spider"]
        said = own_lines.page(OWN, [self.run_of(line + 1)])
        for needed in ("To read: " + SCENE, "run 1, tick 1050", "slain by Spider", "50 ticks after its line", "gives up its pit at 1, 2, 3", f"{line + 1} spider in run 1, over {line}"):
            self.assertIn(needed, said)

    def test_not_over_its_line_it_is_shown_and_not_sent(self):
        said = own_lines.page(OWN, [self.run_of(own_lines.OVER["spider"])])
        self.assertNotIn("To read", said)
        self.assertIn("Shown, not sent: 1 other", said)
        for needed in ("No read is asked of these:", "  - " + SCENE + ", run 1, tick 1050", "slain by Spider", "gives up its pit at 1, 2, 3"):
            self.assertIn(needed, said)

    def test_ten_of_those_not_sent_are_named_and_all_are_counted(self):
        said = own_lines.page(OWN, [self.run_of(1)] * 12)
        self.assertIn("Shown, not sent: 12 other", said)
        self.assertIn("the first 10:", said)
        self.assertEqual(10, said.count("  - " + SCENE))

    def test_what_a_quiet_check_cannot_see_is_said_on_the_verdict(self):
        self.assertIn("says nothing of a change to how players meet skeletons", own_lines.page(OWN, [self.run_of(1)]))

    def test_a_scenes_player_is_named_as_the_replay_names_it(self):
        self.assertEqual(own_lines.player("factions-e40a16seeds-b7b4bec-31102026-kindred-22521"), "R627ef30")


class Text(unittest.TestCase):
    def test_a_line_is_cut_at_its_placeholders_and_comments_print_nothing(self):
        self.assertEqual(own_lines.pieces('LOGGER.info("F-1: {} gives up its pit at {}", name, at); // "said in a comment here"'), ["gives up its pit at"])
        self.assertEqual(own_lines.pieces('* "gives up its pit at last"'), [])

    def test_only_what_main_never_prints_is_its_own(self):
        with tempfile.TemporaryDirectory() as d:
            env = {**os.environ, **{f"GIT_{w}_{k}": v for w in ("AUTHOR", "COMMITTER") for k, v in (("NAME", "t"), ("EMAIL", "t@example.invalid"))}}
            run = lambda *a: subprocess.run(["git", *a], cwd=d, env=env, check=True, capture_output=True, text=True).stdout.strip()
            java = Path(d) / own_lines.CODE[-1] / "A.java"
            java.parent.mkdir(parents=True)
            run("init", "-q", "-b", "main")
            java.write_text('log("{} walks to the portal", n);\n')
            run("add", "-A"), run("commit", "-qm", "a")
            main = run("rev-parse", "HEAD")
            java.write_text('log("{} walks to the portal", n);\nlog("{} walks to the portal", m);\nlog("{} gives up its pit at {}", n, p);\n')
            run("commit", "-qam", "b")
            here = os.getcwd()
            os.chdir(d)
            try:
                self.assertEqual(own_lines.own("HEAD", main), ["gives up its pit at"])
            finally:
                os.chdir(here)


if __name__ == "__main__":
    unittest.main()
