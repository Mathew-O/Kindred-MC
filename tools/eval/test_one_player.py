import contextlib
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest import mock

import one_player as O


class OnePlayerTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)

    def games(self, into, plays, count, skip=(), jar="a", again="", record=False):
        """Every game planned, count(world's place, player, play) deaths in each."""
        for player in O.PLAYERS:
            for play in range(1, plays + 1):
                batch = self.root / into / ("x-%s-p%d%s" % (player.lower(), play, again))
                for i, world in enumerate(O.WORLDS):
                    label = "%s/%s/%d" % (world, player, play)
                    if again and label not in skip:
                        continue
                    (batch / world).mkdir(parents=True)
                    (batch / "build.json").write_text(json.dumps({"build": batch.name}))
                    (batch / world / "run.json").write_text(json.dumps({"jarSha256": jar, "exit": 1, "seconds": 600, "recorder": record}))
                    if label in skip and not again:
                        (batch / world / "console.txt").write_text("one\nSol died\nout of memory\n\n")
                        continue
                    (batch / world / "eval-result.json").write_text(json.dumps({"seed": int(world), "kind": "earned", "complete": True, "ticksRun": 288000,
                        "players": {player: {"deaths": [0] * count(i, player, play), "stages": {}}}}))
        return self.root / into

    def run_it(self, *argv):
        out = io.StringIO()
        with mock.patch.object(O, "stuck", lambda games: {key: 1.0 for key in games}), contextlib.redirect_stdout(out):
            O.main([str(a) for a in argv])
        return out.getvalue()

    def test_twelve_games_in_a_world_count_as_one(self):
        folder = self.games("a", 4, lambda i, player, play: i if player == "Sol" else 0)
        ten = O.worlds(O.deaths(O.collect(folder, 4)[0]))
        self.assertEqual([round(x, 6) for x in ten], [round(i / 3, 6) for i in range(10)])
        # The interval is that of ten numbers, and not of the 120.
        mean, low, high = O.over_worlds(ten)
        self.assertAlmostEqual(high - mean, 2.262 * 1.00922 / 10 ** .5, 4)
        self.assertIn("120 games planned, 120 read; worlds: 10", self.run_it("--plays", 4, folder))

    def test_nothing_is_said_until_every_game_is_there(self):
        folder = self.games("a", 2, lambda *_: 3, skip=("101/Sol/2",))
        with self.assertRaises(SystemExit) as stop:
            self.run_it("--plays", 2, folder)
        self.assertIn("60 games planned, 59 finished. Missing: 101/Sol/2", str(stop.exception))
        self.assertNotIn("Deaths", str(stop.exception))
        self.assertIn("59 read", self.run_it("--plays", 2, folder, "--missing", "101/Sol/2"))
        self.games("a", 2, lambda *_: 3, skip=("101/Sol/2",), again="-again")
        said = self.run_it("--plays", 2, folder)
        self.assertIn("60 read", said)
        self.assertIn("did not finish at first: 1", said)
        self.assertIn("did not finish: 101/Sol/2, exit 1 after 10 min; one | Sol died | out of memory", said)

    def test_three_played_again_are_agreed_to_first(self):
        skip = ("101/Sol/1", "202/Sol/1", "303/Echo/1")
        folder = self.games("a", 2, lambda *_: 3, skip=skip)
        self.games("a", 2, lambda *_: 3, skip=skip, again="-again")
        with self.assertRaisesRegex(SystemExit, "3 games did not finish at first(.|\n)*303/Echo/1, exit 1"):
            self.run_it("--plays", 2, folder)
        self.assertIn("60 read", self.run_it("--plays", 2, folder, "--replays-agreed", 3))

    def test_one_jar(self):
        folder = self.games("a", 1, lambda *_: 1, skip=("101/Sol/1",))
        self.games("a", 1, lambda *_: 1, skip=("101/Sol/1",), jar="b", again="-again")
        with self.assertRaisesRegex(SystemExit, "not one jar"):
            O.collect(folder, 1)

    def test_the_record_is_on_in_all_or_in_none(self):
        folder = self.games("a", 1, lambda *_: 1)
        about = folder / "x-echo-p1" / "303" / "run.json"
        for said in ({"recorder": True}, {}):
            about.write_text(json.dumps({"jarSha256": "a", **said}))
            with self.assertRaisesRegex(SystemExit, "not on in all or off in all"):
                O.collect(folder, 1)

    def test_two_builds_differ_in_it_only_when_said(self):
        a, b = self.games("a", 2, lambda i, *_: 4 + i), self.games("b", 1, lambda i, *_: 4 + i, record=True)
        with self.assertRaisesRegex(SystemExit, "Not compared"):
            self.run_it("--plays", 2, a, "--with", 1, b)
        self.assertIn("30 pairs", self.run_it("--plays", 2, a, "--with", 1, b, "--record-differs"))

    def test_only_the_same_plays_are_compared(self):
        """The reference's plays 3 and 4 went badly: that is no gain of the other build's."""
        a = self.games("a", 4, lambda i, player, play: i + (50 if play > 2 else 0))
        said = self.run_it("--plays", 4, a, "--with", 2, self.games("b", 2, lambda i, *_: i))
        self.assertIn("60 pairs", said)
        self.assertIn("other less reference: 0.00", said)

    def test_another_build_is_compared_world_by_world(self):
        a = self.games("a", 4, lambda i, *_: 4 + i)
        self.assertIn("other build has FEWER", self.run_it("--plays", 4, a, "--with", 2, self.games("b", 2, lambda i, *_: 2 + i + i % 2)))
        self.assertIn("NOT SHOWN", self.run_it("--plays", 4, a, "--with", 2, self.games("c", 2, lambda i, *_: 4 + i + (i % 2) * 2 - (i % 3))))


if __name__ == "__main__":
    unittest.main()
