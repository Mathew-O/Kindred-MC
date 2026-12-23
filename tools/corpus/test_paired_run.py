"""One corpus run for the paired gate (F-27a12): what is kept, what is made again, and when it gives up. A stand-in for gradlew."""
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent / "paired_run.sh"
DONE = 'mkdir -p companion-server-adapter/build; echo "<testsuite/>" > companion-server-adapter/build/corpus-results.xml; echo "== 3 GAME TESTS COMPLETE =="'

REFUSED = "> Could not GET 'https://repo.example/a.jar'. Received status code 429 from server: Too Many Requests"


class OneRun(unittest.TestCase):
    def made(self, gradlew, limit="20s", patience="60"):
        with tempfile.TemporaryDirectory() as at:
            Path(at, "gradlew").write_text("#!/usr/bin/env bash\nn=$(($(cat tries 2>/dev/null || echo 0) + 1)); echo $n > tries\n" + gradlew + "\n")
            # A pkill of its own: the script's would reach servers outside this test.
            Path(at, "bin").mkdir()
            Path(at, "bin", "pkill").write_text("#!/bin/sh\nexit 0\n")
            Path(at, "bin", "pkill").chmod(0o755)
            env = {**os.environ, "PATH": f"{at}/bin:{os.environ['PATH']}", "PAIRED_RUN_REST": "0", "PAIRED_RUN_PAUSE": "1", "PAIRED_RUN_PATIENCE": patience}
            done = subprocess.run(["bash", str(SCRIPT), "out/r", limit], cwd=at, env=env, capture_output=True, text=True, timeout=60)
            return done.returncode, int(Path(at, "tries").read_text()), sorted(p.name for p in Path(at, "out").iterdir()), done.stdout

    def test_failed_scenes_are_a_whole_run(self):
        self.assertEqual(self.made(DONE + "; exit 1")[:3], (0, 1, ["r.log.gz", "r.xml"]))

    def test_a_hang_at_its_stop_loses_nothing(self):
        code, tries, files, said = self.made(DONE + "; sleep 30", "1s")
        self.assertEqual((code, tries, files), (0, 1, ["r.log.gz", "r.xml"]))
        self.assertIn("hung at its stop", said)

    def test_a_run_lost_before_its_end_is_made_again_and_said_so(self):
        code, tries, files, said = self.made(f'[ $n = 1 ] && exit 1\n{DONE}')
        self.assertEqual((code, tries, files), (0, 2, ["r.log.gz", "r.lost-1.log.gz", "r.xml"]))
        self.assertIn("attempt 1 lost", said)

    def test_it_gives_up_with_no_result_rather_than_failures(self):
        code, tries, files, _ = self.made("exit 1")
        self.assertEqual((code, tries), (1, 3))
        self.assertNotIn("r.xml", files)

    def test_a_refused_download_uses_up_no_try(self):
        code, tries, files, said = self.made(f'[ $n -le 4 ] && {{ echo "{REFUSED}"; exit 1; }}\n{DONE}')
        self.assertEqual((code, tries), (0, 5))
        self.assertIn("r.xml", files)
        self.assertEqual(said.count("429"), 4)
        self.assertNotIn("attempt 1 lost", said)

    def test_it_waits_only_so_long_for_a_refused_download(self):
        code, _, files, said = self.made(f'echo "{REFUSED}"; exit 1', patience="2")
        self.assertEqual(code, 1)
        self.assertNotIn("r.xml", files)
        self.assertIn("given up", said)

    def test_after_a_refusal_other_failures_still_have_three_tries(self):
        code, tries, _, said = self.made(f'[ $n = 1 ] && {{ echo "{REFUSED}"; exit 1; }}\nexit 1')
        self.assertEqual((code, tries), (1, 4))
        self.assertIn("attempt 3 lost", said)

    def test_a_429_in_the_games_log_is_not_a_refusal(self):
        code, tries, _, said = self.made('echo "[04:22:43] [Server thread/INFO] (Kindred) Sol is told: status code 429"; exit 1')
        self.assertEqual((code, tries), (1, 3))
        self.assertNotIn("refused", said)


if __name__ == "__main__":
    unittest.main()
