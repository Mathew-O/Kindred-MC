"""A paired gate is refused before any run when its two sides are the same (F-27a12)."""
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

TOOL = os.path.join(os.path.dirname(os.path.abspath(__file__)), "paired_sides.py")
ENV = {**os.environ, "GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@example.invalid",
       "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@example.invalid"}


class Sides(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.git("init", "-q", "-b", "main")
        self.main = self.commit("companion-server-adapter/src/main/java/Play.java", "plays")

    def git(self, *args):
        return subprocess.run(["git", *args], cwd=self.root, env=ENV, check=True, capture_output=True, text=True).stdout.strip()

    def commit(self, path, text):
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text)
        self.git("add", "-A")
        self.git("commit", "-q", "-m", path)
        return self.git("rev-parse", "HEAD")

    def ask(self, *args):
        done = subprocess.run([sys.executable, TOOL, *args], cwd=self.root, env=ENV, capture_output=True, text=True)
        return done.returncode, done.stdout

    def test_the_same_commit_on_both_sides_is_refused_and_said(self):
        code, said = self.ask(self.main, "main")
        self.assertEqual(code, 2)
        self.assertIn("is on both sides", said)

    def test_two_commits_with_the_same_code_are_refused_and_said(self):
        other = self.commit("docs/evidence/x.md", "words")
        code, said = self.ask(other, self.main)
        self.assertEqual(code, 2)
        self.assertIn("two commits with the same code", said)

    def test_a_real_pair_runs(self):
        other = self.commit("companion-server-adapter/src/main/java/Play.java", "plays otherwise")
        self.assertEqual(self.ask(other, self.main)[0], 0)

    def test_a_build_file_in_a_module_is_code(self):
        other = self.commit("companion-server-adapter/build.gradle", "a flag")
        self.assertEqual(self.ask(other, self.main)[0], 0)

    def test_only_the_replays_own_code_differing_is_a_pair_unless_both_sides_run_the_same(self):
        other = self.commit("companion-server-adapter/src/gametest/java/ReplayGameTests.java", "stages otherwise")
        self.assertEqual(self.ask(other, self.main)[0], 0)
        self.assertEqual(self.ask(other, self.main, "--same-replay")[0], 2)


if __name__ == "__main__":
    unittest.main()
