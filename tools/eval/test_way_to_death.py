import unittest

import way_to_death as w

START = "[10:00:00] [Server thread/INFO]: "


def said(rest, y=12):
    return START + "F-25c4iq: Sol woke at 1, 70, -2, 20 ticks after it died at 100, %d, -2 %s (tick 6000)" % (y, rest)


HERE = "99 off on the level and 58 down, by day: "
WAY = "its own way in there 12 steps from daylight at 90, 64, -2, 89 off"


class WayToDeathTest(unittest.TestCase):
    def test_each_class(self):
        for rest, kind in ((HERE + WAY, "way known"), (HERE + WAY + ", ending 9 short of it", "way short"), (HERE + "no way of its own in there known", "no way"),
                           (HERE + "it died under the open sky or a step from it", "open sky"), ("in another dimension, the_nether", "other world")):
            self.assertEqual(w.waking(said(rest))["class"], kind)
        row = w.waking(said(HERE.replace("day", "night") + WAY, -51))
        self.assertEqual((row["off"], row["y"], row["night"], row["steps"]), (99, -51, True, 12))

    def test_new_words_are_counted_as_not_understood(self):
        self.assertEqual(w.read([said(HERE + "something new")]), ([], 0, 1))

    def test_the_far_ones_by_themselves_and_a_waking_without_a_line(self):
        near = said("30 off on the level and 0 down, by day: " + WAY)
        game = [START + "Sol respawned at 1, 70, -2", said(HERE + WAY), START + "Sol respawned at 1, 70, -2", near, START + "Sol respawned at 1, 70, -2",
                said(HERE + "no way of its own in there known"), START + "Sol respawned at 1, 70, -2"]
        text = "\n".join(w.report([w.read(game)]))
        self.assertIn("4 wakings, 3 with the line", text)
        self.assertIn("1 of 2 knew their way in, 1 of them woke by day; its steps: 12", text)

    def test_no_line_is_unknown(self):
        self.assertIn("unknown", "\n".join(w.report([w.read([START + "Sol respawned at 1, 70, -2"])])))


if __name__ == "__main__":
    unittest.main()
