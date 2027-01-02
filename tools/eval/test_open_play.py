"""open_play.py on samples and lines written here: what counts as time without a skill, and what is left unobserved."""
import gzip
import json
import tempfile
import unittest
from pathlib import Path

import open_play as O


def frame(tick, skill=None, health=20.0):
    player = {"name": "Kindred", "health": health, "intent": {"stage": "none", "skill": skill, "stuck": 0}}
    return {"tick": tick, "players": [] if skill is None else [player]}


def part(*frames):
    return {"profile": "events", "frames": list(frames)}


def said(text):
    return "[01:02:03] [Server thread/INFO]: %s\n" % text


class OpenPlay(unittest.TestCase):
    def test_a_sample_stands_for_its_stride(self):
        t = O.time_spent([part(frame(0, "idle"), frame(20, "idle"), frame(40, "native_goto")), part(frame(60, "idle"))], "Kindred", 80)
        self.assertEqual((20, 60, 0, 40), (t["skillRunning"], t["noSkill"], t["unobserved"], t["longestNoSkill"]))
        self.assertEqual({"native_goto": 20}, t["bySkill"])

    def test_a_gap_is_unobserved_and_ends_the_stretch(self):
        t = O.time_spent([part(frame(0, "idle"), frame(100, "idle"))], "Kindred", 120)
        self.assertEqual((40, 80, 20), (t["noSkill"], t["unobserved"], t["longestNoSkill"]))

    def test_out_of_the_world_is_unobserved_and_dead_is_its_own(self):
        t = O.time_spent([part(frame(0), frame(20, "idle", 0.0), frame(40, "native_wait"))], "Kindred", 60)
        self.assertEqual((20, 20, 20, 0), (t["unobserved"], t["dead"], t["skillRunning"], t["noSkill"]))

    def test_no_recording_gives_no_time(self):
        self.assertIsNone(O.time_spent([], "Kindred", 100))

    def test_steps_and_notes_are_one_players(self):
        s = O.steps([said("Kindred native_goto COMPLETED [To its bed for the night]"), said("Kindred native_goto BLOCKED: No walkable route [a]"),
                     said("Kindred native_goto BLOCKED: No walkable route [a]"), said("Kindred native_goto BLOCKED: No walkable route [b]"),
                     said("Kindred base: Stone tools first"), said("Sol native_eat COMPLETED"), "not a log line\n"], "Kindred")
        self.assertEqual(({"completed": 1, "blocked": 3}, 1, 1), (s["ended"], s["distinctCompleted"], s["refusedAgain"]))
        self.assertEqual({"base": ["Stone tools first"]}, s["quoted"])

    def test_a_seed_folder_read_whole(self):
        with tempfile.TemporaryDirectory() as d:
            folder = Path(d)
            (folder / "view").mkdir()
            for i in (10, 9):  # By number, not by name.
                with gzip.open(folder / "view" / ("%d.json.gz" % i), "wt", encoding="utf-8") as f:
                    json.dump(part(frame(i * 20 - 180, "idle")), f)
            (folder / "console.txt").write_text(said("Kindred native_eat COMPLETED"), encoding="utf-8")
            result = {"seed": 7, "scenario": "goal=none", "kind": "earned", "complete": True, "ticksRun": 40,
                      "players": {"Kindred": {"stages": {}, "deaths": [], "deathsNotListed": 2}}}
            (folder / "eval-result.json").write_text(json.dumps(result), encoding="utf-8")
            got = O.read(folder)
            self.assertEqual((40, 2, 1), (got["time"]["noSkill"], got["deaths"], got["distinctCompleted"]))
            self.assertRaises(ValueError, O.read, folder, None, "Sol")


if __name__ == "__main__":
    unittest.main()
