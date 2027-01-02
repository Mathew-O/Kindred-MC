import unittest

from hand_overs import hand_overs, tally


def console(*lines):
    return ["[%s] [Server thread/INFO]: %s\n" % line for line in lines]


class HandOverTests(unittest.TestCase):
    def read(self, *lines):
        return [(r["item"], r["firstHolder"], r["verified"], r["seconds"]) for r in hand_overs(console(*lines))]

    def test_who_had_it(self):
        gave = ("10:00:00", "Kindred handed over gold boots for Sol")
        for who, holder, verified in (("Sol", "receiver", True), ("Kindred", "giver", False), ("Echo", "another", False)):
            self.assertEqual(self.read(gave, ("10:00:02", who + " picked up 1 minecraft:golden_boots")),
                             [("golden_boots", holder, verified, 2)])

    def test_unknown_is_not_a_no(self):
        gave = ("23:59:50", "Kindred handed over an iron sword for Sol")
        self.assertEqual(self.read(gave), [("iron_sword", None, None, None)])
        self.assertEqual(self.read(gave, ("00:00:11", "Sol picked up 1 minecraft:iron_sword")), [("iron_sword", None, None, None)])
        self.assertEqual(self.read(gave, ("00:00:10", "Sol picked up 1 minecraft:iron_sword")), [("iron_sword", "receiver", True, 20)])
        self.assertEqual(self.read(gave, ("23:59:51", "Sol picked up 1 minecraft:iron_ingot")), [("iron_sword", None, None, None)])

    def test_one_pick_up_proves_one_hand_over(self):
        gave = ("10:00:00", "Echo handed over an iron sword for Sol")
        got = self.read(gave, gave, gave, ("10:00:01", "Sol picked up 1 minecraft:iron_sword"),
                        ("10:00:01", "Echo picked up 1 minecraft:iron_sword"))
        self.assertEqual(got, [("iron_sword", "receiver", True, 1), ("iron_sword", "receiver", False, 1), ("iron_sword", "receiver", None, None)])

    def test_talk_of_a_hand_over_is_none(self):
        self.assertEqual(self.read(("10:00:00", "Kindred hands over to Sol from 3.46 off, within its toss (F-22c178)")), [])

    def test_the_repaired_line_is_another_claim(self):
        says = ("10:00:03", "Echo handed over an iron sword for Sol: Sol picked it up after 48 ticks (F-25c4ij)")
        for lines, verified in (((("10:00:02", "Sol picked up 1 minecraft:iron_sword"), says), True), ((says,), None),
                                ((("10:00:02", "Echo picked up 1 minecraft:iron_sword"), says), None)):
            row, = hand_overs(console(*lines))
            self.assertEqual((row["said"], row["item"], row["verified"]), ("picked up", "iron_sword", verified))
            self.assertEqual(tally([row]), {"recorded": 0, "verified": 0, "refuted": 0, "unknown": 0, "saidPickedUp": 1})

    def test_tally(self):
        self.assertEqual(tally([{"said": "tossed", "verified": v} for v in (True, False, None, None)]),
                         {"recorded": 4, "verified": 1, "refuted": 1, "unknown": 2, "saidPickedUp": 0})


if __name__ == "__main__":
    unittest.main()
