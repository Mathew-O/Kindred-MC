import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest import mock

import probe
import sealed

AI = "[11:45:46] [Server thread/INFO]: %s[Kindred native player] logged in with entity id 3 at (49.5, 65.0, 32.5)\n[11:45:46] [Server thread/INFO]: %s joined the game\n"
SOL = AI % ("Sol", "Sol")
PERSON = "[12:00:00] [Server thread/INFO]: Visitor[/192.0.2.7:5123] logged in with entity id 9 at (1.5, 65.0, 2.5)\n[12:00:00] [Server thread/INFO]: Visitor joined the game\n"


class RecordTest(unittest.TestCase):
    """The players' record leaves a run's folder, and is kept only sealed and only from a game with no person in it."""

    PASSWORD = "correct-Horse7battery!staple9Zebra#quilt"

    @classmethod
    def setUpClass(cls):
        cls.key = sealed.private(cls.PASSWORD)

    def setUp(self):
        patched = mock.patch.object(sealed, "public", return_value=self.key.public_key)
        self.public = patched.start()
        self.addCleanup(patched.stop)

    def run_of(self, console=SOL, cached=("Sol",), shards=("x-00000.jsonl",)):
        """A run's folder in a new place of its own, which is then the working directory."""
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.addCleanup(os.chdir, os.getcwd())
        self.root = Path(tmp.name)
        os.chdir(self.root)
        run = self.root / "run" / "101"
        (run / "experience").mkdir(parents=True)
        (run / "run.json").write_text("{\"exit\": 0}")
        if console is not None:
            (run / "console.txt").write_text(console)
        (run / "usercache.json").write_text(json.dumps([{"name": n, "uuid": "u"} for n in cached]))
        for name in shards:
            (run / "experience" / name).write_text("{}\n")
        return run

    def test_ai_players_alone(self):
        run = self.run_of()
        self.assertNotIn("warning", probe.record(run, "recorded"))
        self.assertEqual([str(p.relative_to(self.root / "recorded")) for p in (self.root / "recorded").rglob("*") if p.is_file()],
                         ["101/experience/x-00000.jsonl.sealed"])
        closed = (self.root / "recorded/101/experience/x-00000.jsonl.sealed").read_bytes()
        self.assertNotIn(b"{}", closed)
        self.assertEqual(sealed.unseal(closed, self.key), b"{}\n")
        self.assertFalse((run / "experience").exists())
        info = json.loads((run / "run.json").read_text())
        self.assertEqual((info["exit"], info["experience"]["kept"], list(info["experience"]["files"])), (0, True, ["x-00000.jsonl"]))

    def test_a_person_and_every_doubt_leave_it_out(self):
        for what in ({"console": SOL + PERSON}, {"cached": ("Sol", "Visitor")}, {"console": None}, {"console": "nothing\n"},
                     {"console": SOL + "[12:00:00] [Server thread/INFO]: Visitor joined the game\n"},
                     {"console": SOL + "[12:00:00] [Server thread/INFO]: Sol[/192.0.2.7:5123] logged in with entity id 9 at (1.5, 65.0, 2.5)\n"}):
            with self.subTest(what):
                run = self.run_of(**what)
                said = probe.record(run, "recorded")
                self.assertTrue(said.startswith("::warning::101: NO RECORD KEPT"))
                self.assertNotIn("Visitor", said)
                self.assertFalse((run / "experience").exists())
                self.assertFalse((self.root / "recorded").exists())
                self.assertFalse(json.loads((run / "run.json").read_text())["experience"]["kept"])

    def test_with_no_key_nothing_goes(self):
        self.public.return_value = None
        self.assertIn("NO RECORD KEPT of its players: there is no key", probe.record(self.run_of(), "recorded"))
        self.assertFalse((self.root / "recorded").exists())

    def test_the_password_gives_one_key_and_a_weak_one_none(self):
        self.assertEqual(bytes(sealed.private(" %s\n" % self.PASSWORD)), bytes(self.key))
        for weak in ("", "short", "a" * 40):
            with self.assertRaises(ValueError):
                sealed.private(weak)

    def test_none_written_is_said(self):
        self.assertIn("none was written", probe.record(self.run_of(shards=()), "recorded"))


if __name__ == "__main__":
    unittest.main()
