"""The paired gate's judge (F-27a12): its exact tests, what sends it for more runs, what stops a branch, and what cannot be judged."""
import contextlib
import io
import itertools
import os
import sys
import tempfile
import unittest
from math import comb
from pathlib import Path
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import paired  # noqa: E402


def runs(count, **failing):
    """count runs of 40 scenes; failing: scene -> (in how many of the runs, how)."""
    out = [{f"s{i}": "pass" for i in range(40)} for _ in range(count)]
    for scene, (times, how) in failing.items():
        for r in out[:times]:
            r[scene] = how
    return out


class Exact(unittest.TestCase):
    def test_one_scene_is_fishers_test(self):
        for b, m in itertools.product(range(4), repeat=2):
            if 0 < b + m < 6:
                self.assertAlmostEqual(paired.stratified([b], [m], 3), paired.fisher(b, m, 3))
        self.assertAlmostEqual(paired.fisher(3, 0, 3), 1 / 20)

    def test_several_scenes_are_every_way_of_dealing_the_runs_out(self):
        failures = [[1, 1, 0, 0, 1, 0], [0, 1, 0, 0, 0, 0], [1, 1, 1, 0, 1, 0]]  # the branch's runs first
        seen = sum(sum(f[:3]) for f in failures)
        ways = [[sum(f[i] for i in pick) for pick in itertools.combinations(range(6), 3)] for f in failures]
        worse = sum(a + b + c >= seen for a, b, c in itertools.product(*ways))
        got = paired.stratified([sum(f[:3]) for f in failures], [sum(f[3:]) for f in failures], 3)
        self.assertAlmostEqual(got, worse / comb(6, 3) ** 3)

    def test_a_scene_that_never_or_always_fails_says_nothing(self):
        self.assertAlmostEqual(paired.stratified([3, 0, 3], [3, 0, 0], 3), 1 / 20)
        self.assertEqual(paired.stratified([3, 0], [3, 0], 3), 1.0)

    def test_an_intermittent_scene_counts(self):
        self.assertLess(paired.stratified([2] * 12, [1] * 12, 3), paired.ALL_P)


class Judged(unittest.TestCase):
    def test_no_difference_passes_and_asks_for_no_more_runs(self):
        sides = paired.Sides(runs(3, s1=(1, "zombie"), s2=(3, "lava")), runs(3, s1=(1, "zombie"), s2=(3, "lava")))
        self.assertFalse(paired.first(sides)[0])
        self.assertTrue(paired.page(sides, {})[1])

    def test_an_unclear_first_look_asks_for_more_and_never_stops(self):
        sides = paired.Sides(runs(3, **{f"s{i}": (2, "zombie") for i in range(4)}), runs(3, **{f"s{i}": (1, "zombie") for i in range(4)}))
        more, whole, _, _ = paired.first(sides)
        self.assertTrue(more)
        self.assertGreater(whole, paired.ALL_P)

    def test_harm_across_scenes_stops_it(self):
        sides = paired.Sides(runs(3, **{f"s{i}": (2, "stuck") for i in range(15)}), runs(3, **{f"s{i}": (1, "stuck") for i in range(15)}))
        text, passed = paired.page(sides, {})
        self.assertFalse(passed)
        self.assertIn("all scenes together", text)
        self.assertIn("cannot account for the excess", text)

    def test_one_kind_of_death_stops_it_when_others_fall(self):
        branch = runs(6, **{f"s{i}": (3, "drowned") for i in range(8)})
        main = runs(6, **{f"s{i}": (3, "zombie") for i in range(8)})
        sides = paired.Sides(branch, main)
        self.assertGreater(sides.all_p(), 0.4)
        stops, _, _ = paired.verdict(sides, {})
        self.assertEqual(["drowned" in s for s in stops], [True])

    def test_kinds_that_killed_nobody_do_not_weaken_the_others(self):
        branch, main = runs(6, **{f"s{i}": (3, "drowned") for i in range(8)}), runs(6)
        alone = paired.Sides(branch, main).kinds()["drowned"][2]
        for r in branch + main:
            r["s30"] = "zombie"
        self.assertAlmostEqual(paired.Sides(branch, main).kinds()["drowned"][2], min(1.0, 2 * alone))

    def test_one_broken_scene_is_run_alone_and_stops_it(self):
        # As many failures on main, in other scenes: only the single scene speaks.
        sides = paired.Sides(runs(3, s7=(3, "fall"), s8=(2, "zombie"), s9=(1, "zombie")), runs(3, s20=(3, "fall"), s21=(2, "zombie"), s22=(1, "zombie")))
        self.assertEqual(sides.alone(), ["s7", "s8"])
        alone = paired.alone_results(["s7", "s8"], [{"s7": "fall", "s8": "pass"}] * 10, [{"s7": "pass", "s8": "pass"}] * 10)
        stops, _, _ = paired.verdict(sides, alone)
        self.assertEqual(len(stops), 1)
        self.assertIn("s7, 10 against 0", stops[0])

    def test_a_scene_main_fails_as_often_alone_does_not_stop_it(self):
        sides = paired.Sides(runs(3, s7=(3, "fall")), runs(3))
        half = [{"s7": "fall"}] * 6 + [{"s7": "pass"}] * 4
        self.assertTrue(paired.page(sides, paired.alone_results(["s7"], half, half))[1])

    def test_a_scene_with_no_result_failed_and_a_scene_on_one_side_is_named_not_judged(self):
        branch, main = runs(3), runs(3)
        del branch[0]["s1"]
        for r in branch:
            r["new"] = "zombie"
        sides = paired.Sides(branch, main)
        self.assertEqual(sum(sides.count(sides.branch)), 1)
        self.assertIn("on branch only: new", paired.page(sides, {})[0])


class SentForARead(unittest.TestCase):
    def kinds(self, branch, main):
        """The same scenes fail on both sides; how many of them by a zombie differs."""
        def side(zombies):
            out = [dict(r) for r in runs(6)]
            for i, r in enumerate(out):
                r.update({f"s{j}": "zombie" if i < zombies else "stuck" for j in range(4)})
            return out
        return paired.Sides(side(branch), side(main))

    def test_a_kind_over_the_read_level_is_sent_and_does_not_stop(self):
        sides = self.kinds(4, 2)
        self.assertTrue(paired.KIND_P < sides.kinds()["zombie"][2] <= paired.READ_P)
        text, passed = paired.page(sides, {})
        self.assertTrue(passed)
        self.assertIn("To read: the zombie deaths, 16 against 8 (corrected p", text)
        self.assertIn("of 6 runs: s3 4 against 2", text)

    def test_the_same_deaths_are_not_sent(self):
        text, passed = paired.page(self.kinds(3, 3), {})
        self.assertTrue(passed)
        self.assertNotIn("To read", text)
        self.assertIn("no broad harm", text)

    def test_zombies_over_mains_long_run_mean_are_sent_with_as_many_on_main(self):
        rows = [{f"s{j}": "zombie" if j < 42 else "pass" for j in range(60)} for _ in range(3)]
        text, passed = paired.page(paired.Sides(rows, rows), {})
        self.assertTrue(passed)
        self.assertIn(f"42.0 a run, read over {paired.ZOMBIES_READ}", text)

    def test_a_scene_four_worse_alone_is_named_and_three_is_not(self):
        text, passed = paired.page(self.kinds(3, 3), {"s1": (5, 1, 0.07), "s2": (5, 2, 0.18)})
        self.assertTrue(passed)
        self.assertIn("To read: s1, 5 against 1 of 10 alone", text)
        self.assertNotIn("To read: s2", text)

    def test_a_stopped_branch_is_stopped_and_not_only_sent(self):
        text, passed = paired.page(self.kinds(6, 0), {})
        self.assertFalse(passed)
        self.assertNotIn("To read", text)


class AgainstItself(unittest.TestCase):
    def test_a_commit_split_against_itself_is_seldom_stopped(self):
        # 20 runs, each scene failing in its own share of them, spread over the runs.
        same = [{f"s{i}": "zombie" if (r * 7 + i * 3) % 20 < i % 20 else "pass" for i in range(40)} for r in range(20)]
        self.assertLessEqual(paired.splits(same, 40), 4)
        self.assertIn("against itself", paired.page(paired.Sides(same, same), {})[0])

    def test_a_gates_own_runs_are_too_few_to_split(self):
        self.assertNotIn("against itself", paired.page(paired.Sides(runs(6), runs(6)), {})[0])


class Unjudged(unittest.TestCase):
    def test_the_sides_must_have_the_same_number_of_runs(self):
        with self.assertRaises(paired.Unjudged):
            paired.Sides(runs(3), runs(2))
        with self.assertRaises(paired.Unjudged):
            paired.Sides([], [])

    def test_a_scene_alone_must_have_every_run(self):
        with self.assertRaises(paired.Unjudged):
            paired.alone_results(["s7"], [{"s7": "fall"}] * 10, [{"s7": "pass"}] * 9)


class FromFiles(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)

    def run_file(self, name, body, log=""):
        path = Path(self.dir.name) / f"{name}.xml"
        path.write_text(f"<testsuite>{body}</testsuite>")
        (Path(self.dir.name) / f"{name}.log").write_text(log)
        return path

    def test_a_failure_is_its_death_in_the_run_or_stuck(self):
        log = ("Corpus scene a placed at 100, -60, 200\n"
               "(Minecraft) R1_1[Kindred native player] logged in with entity id 7 at (101.5, -50.0, 201.5)\n"
               "(Kindred) R1_1 died at 101, -50, 201: R1_1 was slain by Zombie (tick 90, night)\n")
        path = self.run_file("results-1", '<testcase name="corpus.spacer.a"/>'
                             '<testcase name="corpus.a"><failure message="(100, -60, 200) Replay 1: died again, as it did (Sol drowned)"/></testcase>'
                             '<testcase name="corpus.b"><failure message="Replay 1: still in its stuck spell"/></testcase>'
                             '<testcase name="corpus.c"/>', log)
        self.assertEqual(paired.outcomes(path), {"a": "zombie", "b": "stuck", "c": "pass"})

    def test_exit_codes(self):
        good = self.run_file("good", '<testcase name="corpus.a"/>')
        bad = self.run_file("bad", "".join(f'<testcase name="corpus.x{i}"><failure message="stuck"/></testcase>' for i in range(9)))
        well = self.run_file("well", "".join(f'<testcase name="corpus.x{i}"/>' for i in range(9)))
        for args, code in ((["verdict", "--branch", good, "--main", good], 0), (["verdict", "--branch", bad, bad, "--main", well, well], 2),
                           (["verdict", "--branch", good, good, "--main", good], 2), (["first", "--branch", bad, "--main", well], 0)):
            with mock.patch.object(sys, "argv", ["paired.py", *map(str, args)]), contextlib.redirect_stdout(io.StringIO()), self.assertRaises(SystemExit) as done:
                paired.main()
            self.assertEqual(done.exception.code, code, args)


if __name__ == "__main__":
    unittest.main()
