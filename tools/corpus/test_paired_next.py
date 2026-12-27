"""The paired gate's looks made inside the next jobs (F-27a15): what each reads, and that nothing goes on when two of them differ."""
import json
import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import paired  # noqa: E402
import paired_next as looks  # noqa: E402

ID = "77"
GATE = (HERE.parents[1] / ".github/workflows/corpus-gate.yml").read_text(encoding="utf-8")


class Gate(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.seen = Path(temp.name)

    def run_of(self, side, number, failing=()):
        folder = self.seen / f"paired-run-{side}-{number}-{ID}"
        folder.mkdir()
        fail = '<failure message="x"/>'
        cases = "".join(f'<testcase name="corpus.s{i}">{fail if f"s{i}" in failing else ""}</testcase>' for i in range(30))
        (folder / f"results-{number}.xml").write_text(f"<testsuite>{cases}</testsuite>", encoding="utf-8")
        (folder / f"results-{number}.log").write_text(f"{side} {number}\n", encoding="utf-8")

    def three(self, branch=(), main=(), numbers=(1, 2, 3)):
        for n in numbers:
            self.run_of("branch", n, branch)
            self.run_of("main", n, main)

    def firsts(self, change=None):
        for side in looks.SIDES:
            for n in looks.MORE:
                got = looks.first(self.seen, ID, 3)
                if change and (side, n) == ("main", 5):
                    change(got)
                self.write(f"paired-first-{side}-{n}-{ID}", "first.json", got)

    def seconds(self, runs=3, change=None):
        for side in looks.SIDES:
            for part in looks.PARTS:
                got = looks.look(self.seen, ID, runs)
                if change and (side, part) == ("branch", "6"):
                    change(got)
                self.write(f"paired-look-{side}-{part}-{ID}", "look.json", got)

    def write(self, folder, file, got):
        (self.seen / folder).mkdir(exist_ok=True)
        (self.seen / folder / file).write_text(json.dumps(got), encoding="utf-8")

    def test_clear_after_three_goes_on_with_three_and_the_scenes_paired_py_names(self):
        self.three()
        self.assertFalse(looks.first(self.seen, ID, 3)["more"])
        self.firsts()
        got = looks.look(self.seen, ID, 3)
        self.assertEqual((got["runs"], got["scenes"]), ([1, 2, 3], []))
        self.seconds()
        self.assertEqual(looks.agreed(self.seen, ID, 3), got)

    def test_unclear_after_three_reads_six_and_judges_as_paired_py_does(self):
        self.three(branch=("s1", "s2", "s3"))
        self.assertTrue(looks.first(self.seen, ID, 3)["more"])
        self.firsts()
        self.three(branch=("s1", "s2"), numbers=looks.MORE)
        got = looks.look(self.seen, ID, 3)
        both = [[paired.outcomes(p) for p in sorted(self.seen.glob(f"paired-run-{side}-*/*.xml"))] for side in looks.SIDES]
        self.assertEqual((got["runs"], got["scenes"]), ([1, 2, 3, 4, 5, 6], paired.Sides(*both).alone()))
        self.assertEqual(got["scenes"], ["s1", "s2", "s3"])

    def test_a_late_first_look_does_not_read_its_siblings_run(self):
        self.three(branch=("s1", "s2", "s3"))
        early = looks.first(self.seen, ID, 3)
        self.run_of("branch", 4)
        self.assertEqual(looks.first(self.seen, ID, 3), early)

    def test_a_run_missing_or_twice_is_no_look(self):
        self.three(numbers=(1, 2))
        with self.assertRaisesRegex(looks.Differs, "run 3 of branch: 0 reports"):
            looks.first(self.seen, ID, 3)
        self.three(numbers=(3,))
        (self.seen / f"paired-run-main-3-{ID}/results-9.xml").write_text("<testsuite/>", encoding="utf-8")
        with self.assertRaisesRegex(looks.Differs, "run 3 of main: 2 reports"):
            looks.first(self.seen, ID, 3)

    def test_a_first_look_that_chose_or_read_otherwise_stops_the_gate(self):
        self.three()
        for change in (lambda g: g.update(more=True), lambda g: g["read"].update({next(iter(g["read"])): "0"})):
            self.firsts(change)
            with self.assertRaisesRegex(looks.Differs, "first looks do not all say the same"):
                looks.look(self.seen, ID, 3)

    def test_first_looks_that_agree_on_files_changed_since_stop_the_gate(self):
        self.three()
        self.firsts()
        with (self.seen / f"paired-run-main-2-{ID}/results-2.log").open("a", encoding="utf-8") as f:
            f.write("made again\n")
        with self.assertRaisesRegex(looks.Differs, "read or chose otherwise than this one"):
            looks.look(self.seen, ID, 3)

    def test_a_first_look_not_there_stops_the_gate(self):
        self.three()
        self.firsts()
        (self.seen / f"paired-first-branch-6-{ID}/first.json").unlink()
        with self.assertRaisesRegex(looks.Differs, f"no first.json from paired-first-branch-6-{ID}"):
            looks.look(self.seen, ID, 3)

    def test_asked_for_six_and_one_is_lost_or_three_and_a_fourth_is_there(self):
        self.three(branch=("s1", "s2", "s3"))
        self.firsts()
        self.three(numbers=(4, 5))
        self.run_of("branch", 6)
        with self.assertRaisesRegex(looks.Differs, "run 6 of main"):
            looks.look(self.seen, ID, 3)

    def test_a_run_nobody_asked_for_stops_the_gate(self):
        self.three()
        self.firsts()
        self.run_of("branch", 4)
        with self.assertRaisesRegex(looks.Differs, "runs nobody asked for"):
            looks.look(self.seen, ID, 3)

    def test_second_looks_that_differ_stop_the_verdict(self):
        self.three(branch=("s1",))
        self.firsts()
        if looks.first(self.seen, ID, 3)["more"]:
            self.three(branch=("s1",), numbers=looks.MORE)
        self.seconds(change=lambda g: g.update(scenes=[]))
        with self.assertRaisesRegex(looks.Differs, "second looks do not all say the same"):
            looks.agreed(self.seen, ID, 3)

    def test_a_gate_of_twenty_never_asks_for_more_and_needs_no_first_looks(self):
        self.three(branch=("s1", "s2", "s3"), numbers=range(1, 21))
        self.assertFalse(looks.first(self.seen, ID, 20)["more"])
        got = looks.look(self.seen, ID, 20)
        self.assertEqual((len(got["runs"]), got["scenes"]), (20, ["s1", "s2", "s3"]))

    def test_from_the_command_line(self):
        self.three(branch=("s1", "s2", "s3"))
        out, outputs = self.seen / "look/first.json", self.seen / "outputs"
        ask = [sys.executable, str(HERE / "paired_next.py"), "first", "--seen", str(self.seen), "--id", ID, "--runs", "3", "--out", str(out)]
        done = subprocess.run(ask, capture_output=True, text=True, env={**os.environ, "GITHUB_OUTPUT": str(outputs)})
        self.assertEqual((done.returncode, outputs.read_text()), (0, "more=true\n"), done.stderr)
        self.assertEqual(json.loads(out.read_text()), looks.first(self.seen, ID, 3))
        (self.seen / f"paired-run-main-1-{ID}/results-1.xml").unlink()
        outputs.unlink()
        summary = self.seen / "summary"
        done = subprocess.run(ask, capture_output=True, text=True, env={**os.environ, "GITHUB_OUTPUT": str(outputs), "GITHUB_STEP_SUMMARY": str(summary)})
        self.assertEqual((done.returncode, outputs.exists()), (2, False))
        self.assertIn("The gate cannot go on: run 1 of main", summary.read_text())
        self.assertIn("The gate cannot go on: run 1 of main", done.stderr)


class Workflow(unittest.TestCase):
    """The names and shares the script expects are the workflow's own."""

    def job(self, name):
        return re.search(rf"^  {name}:\n(.*?)(?=^  \w+:\n|\Z)", GATE, re.S | re.M)[1]

    def test_the_jobs_match(self):
        more, alone = self.job("paired_more"), self.job("paired_alone")
        self.assertIn(f"run: {looks.MORE}", more)
        self.assertIn(f"inputs.paired_runs == '{looks.FIRST}'", more)
        self.assertEqual(re.findall(r"'(\d+)[ \d]*'", re.search(r"rounds: \[(.*)\]", alone)[1]), list(looks.PARTS))
        for job, name in ((more, "paired-first-${{ matrix.side }}-${{ matrix.run }}-${{ github.run_id }}"), (alone, "paired-look-${{ matrix.side }}-")):
            self.assertIn(f"name: {name}", job)

    def test_each_job_fetches_only_what_its_look_reads(self):
        """A sibling made again deletes its own artifact first: one that fetched it meanwhile would fail."""
        self.assertIn(f"pattern: paired-run-*-[1-{looks.FIRST}]-${{{{ github.run_id }}}}\n", self.job("paired_more"))
        self.assertIn("pattern: paired-{run,first}-*-${{ github.run_id }}\n", self.job("paired_alone"))

    def test_nothing_is_played_before_its_look(self):
        for name, step in (("paired_more", "first"), ("paired_alone", "look")):
            before, after = self.job(name).split("setup-java", 1)
            self.assertIn(f"paired_next.py {step} ", before)
            steps = re.split(r"^      - ", "      - x\n        uses: actions/setup-java" + after, flags=re.M)[2:]
            self.assertTrue(steps and all(f"steps.{step}.outputs." in s.split("\n")[0] for s in steps), steps)


if __name__ == "__main__":
    unittest.main()
