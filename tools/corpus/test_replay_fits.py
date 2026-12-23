"""replay_fits.sh's three answers, in a small repository with a stand-in for gradlew."""
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent / "replay_fits.sh"
REPLAY = "companion-server-adapter/src/gametest/java/dev/kindred/fabric/ReplayGameTests.java"
# Builds unless the replay's code calls what this main has not got.
GRADLEW = """#!/usr/bin/env bash
[ -f download-fails ] && { echo "Could not GET 'https://example.invalid/a.jar'"; exit 1; }
need=$(cat %s); [ -d companion-server-adapter/src/corpus/this-week ] || { echo "error: last week's scenes"; exit 1; }
grep -q "$need" has || { echo "ReplayGameTests.java:1: error: cannot find symbol"; echo "  $need"; exit 1; }
""" % REPLAY


class ReplayFits(unittest.TestCase):
    def setUp(self):
        self.dir = Path(self.enterContext(tempfile.TemporaryDirectory()))
        self.repo = self.dir / "repo"
        self.repo.mkdir()
        self.git("init", "-q")

    def git(self, *args):
        env = {**os.environ, "GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@example.invalid", "GIT_COMMITTER_NAME": "t",
               "GIT_COMMITTER_EMAIL": "t@example.invalid"}
        return subprocess.run(["git", "-C", self.repo, *args], check=True, capture_output=True, text=True, env=env).stdout.strip()

    def commit(self, has, need, scenes, *more):
        for path, text in {"gradlew": GRADLEW, "has": has, REPLAY: need, f"companion-server-adapter/src/corpus/{scenes}/a.json": "{}",
                           **{m: "" for m in more}}.items():
            (self.repo / path).parent.mkdir(parents=True, exist_ok=True)
            (self.repo / path).write_text(text)
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "x")
        return self.git("rev-parse", "HEAD")

    def fits(self, this, other):
        done = subprocess.run(["bash", SCRIPT, this, other, self.dir / "other"], cwd=self.repo, capture_output=True, text=True,
                              env={**os.environ, "REPLAY_FITS_REST": "0"})
        self.assertFalse((self.dir / "other").exists(), "Its checkout is taken away")
        return done.returncode, done.stdout

    def test_builds(self):
        last = self.commit("ground", "ground", "last-week")
        this = self.commit("ground memory", "ground", "this-week")
        code, said = self.fits(this, last)
        self.assertEqual(0, code, said)

    def test_needs_what_last_weeks_main_has_not_got(self):
        last = self.commit("ground", "ground", "last-week")
        this = self.commit("ground memory", "memory", "this-week")
        code, said = self.fits(this, last)
        self.assertEqual(2, code, said)
        self.assertIn("Not judged this week:", said)
        self.assertIn("cannot find symbol", said)

    def test_a_failed_download_is_no_answer(self):
        last = self.commit("ground", "ground", "last-week", "download-fails")
        this = self.commit("ground memory", "memory", "this-week")
        self.assertEqual(1, self.fits(this, last)[0])


if __name__ == "__main__":
    unittest.main()
