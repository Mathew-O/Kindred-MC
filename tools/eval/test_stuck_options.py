import json
import unittest

import stuck_options as s


def line(options, tried=(), running="Iron: Mine iron ore - Tunnel toward iron: clear 1, 2, 3", **more):
    row = {"v": 1, "player": "A", "spell": 1, "tick": 4600, "since": 1000, "running": running, "complete": False,
           "options": [{"step": "X", "for": "x", "refused": c, "detail": d, "told": 1} for c, d in options],
           "tried": [{"step": w, "refused": c, "detail": "", "told": 1, "times": 1} for w, c in tried]}
    return {**row, **more}


def said(row):
    return "[10:00:00] [Server thread/INFO] (Kindred) stuck options: " + json.dumps(row)


class StuckOptionsTest(unittest.TestCase):
    def test_each_class(self):
        self.assertEqual(s.classify(line([("no_route", ""), ("night", "")])), "waiting")
        self.assertEqual(s.classify(line([("no_route", ""), ("may_not_dig", "")])), "refused")
        self.assertEqual(s.classify(line([("no_task", ""), (None, "")])), "under way")
        self.assertEqual(s.classify(line([("no_route", ""), ("no_task", "")])), "not told")
        self.assertEqual(s.classify(line([("no_route", ""), ("not_asked", "")])), "not told")
        self.assertEqual(s.classify(line([])), "not told")

    def test_what_had_failed_already_is_no_way_on(self):
        self.assertEqual(s.classify(line([(None, "")], [("Tunnel toward iron: clear 7, 8, -9", "no_route")])), "refused")
        self.assertEqual(s.classify(line([("set_aside", "Walk to 1, 2, 3")], [("Walk to 4, 5, 6", "no_route")])), "refused")
        self.assertEqual(s.classify(line([("set_aside", "Walk to 1, 2, 3")])), "waiting")

    def test_minutes_ends_and_what_is_not_known(self):
        end = {"v": 1, "player": "A", "spell": 1, "end": True, "tick": 13000, "by": "rescue"}
        r = s.read([[said(line([("night", "")])), said(end), said(line([("no_route", "")], spell=2)), "stuck options: {broken"]])
        self.assertEqual((r["spells"], r["endUnknown"], r["unread"]), (2, 1, 1))
        self.assertAlmostEqual(r["perClass"]["waiting"], 10)
        self.assertAlmostEqual(r["perClass"]["refused"], 3)
        self.assertEqual(r["by"], {"rescue": 1, "end unknown": 1})

    def test_players_of_two_games_are_not_mixed(self):
        self.assertEqual(s.read([[said(line([("night", "")]))], [said(line([("night", "")]))]])["spells"], 2)

    def test_a_count_begun_again_drops_nothing(self):
        again = said(line([("night", "")]))
        end = said({"v": 1, "player": "A", "spell": 1, "end": True, "tick": 13000, "by": "death"})
        r = s.read([[again, again, end, said({"v": 1, "player": "B", "spell": 1, "end": True, "tick": 9, "by": "gain"})]])
        self.assertEqual((r["spells"], r["endUnknown"], r["unread"]), (2, 1, 1))

    def test_no_split_when_too_much_is_not_told_and_none_read_as_zero(self):
        self.assertIn("No split", "\n".join(s.report(s.read([[said(line([("no_task", "")]))]]))))
        self.assertIn("unknown, not zero", "\n".join(s.report(s.read([[]]))))


if __name__ == "__main__":
    unittest.main()
