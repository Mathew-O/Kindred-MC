import unittest

import deaths_by_change as d


def log(*lines):
    return ["F-25c6j8: Echo asked again at tick 1000, the answer kept", *lines]


END = " (tick 1100, day, under cover, hunger 9, armour 6, holding air, no shield; doing \"x\")"


class Deaths(unittest.TestCase):
    def met(self, *lines, words="Echo was slain by Zombie", at="0, 60, 0"):
        return d.read(log(*lines, "Echo died at " + at + ": " + words + END), "1")[0]["met"]

    def test_food_with_an_animal_before(self):
        hunt, look = "Echo goal at 100 64 0: Wood: Stock some food - Hunt cow", "Echo goal at 0 64 0: End: hurt and out of food - Explore east for animals"
        self.assertIn("herds", self.met(hunt, look))
        self.assertNotIn("herds", self.met(hunt.replace("100", "400"), look))
        self.assertNotIn("herds", self.met(look))

    def test_stopped_again_and_again_unless_answered(self):
        stop = "Echo native_goto CANCELLED: A hostile mob is attacking; fight back first [try elsewhere, toward 1, 2, 3]"
        self.assertIn("plan", self.met(stop, stop))
        self.assertNotIn("plan", self.met(stop))
        self.assertNotIn("plan", self.met(stop, stop, "Echo goal at 0 60 0: End: fight back - Fight zombie"))

    def test_a_pearl_hunt_begun_hurt(self):
        goal = "Echo goal at 0 60 0: End: An enderman in sight: its pearl - Fight enderman"
        fight = "Echo fight starts with enderman: health 7.0, food 5; mobs within 8 none; light 0"
        self.assertIn("pearl", self.met(goal, fight))
        self.assertNotIn("pearl", self.met(goal, fight.replace("7.0", "18.0")))
        self.assertNotIn("pearl", self.met(fight))

    def test_a_fall_wants_a_landing(self):
        into = "Echo steps through the portal from overworld: food 20"
        goal = "Echo goal at 0 79 0: End: Find a Nether fortress for blazes - Make a way west for a fortress: walk on"
        lava = "Echo hazard spell at 0, 66, 0 in the_nether: trigger hazard; saw lava under it (0, -1, 0)"
        self.assertEqual("13 down", self.met(into, goal, lava)["fall"])
        self.assertNotIn("fall", self.met(into, goal, "Echo goal at 0 66 0: End: Explore west for a fortress"))
        self.assertNotIn("fall", self.met(goal, lava))

    def test_nothing_carries_over_a_death(self):
        stop = "Echo native_goto CANCELLED: A hostile mob is attacking; fight back first [try elsewhere, toward 1, 2, 3]"
        end = "Echo died at 0, 60, 0: Echo was slain by Zombie" + END
        self.assertEqual([1, 0], [len(x["met"]) for x in d.read(log(stop, stop, end, end), "1")])


if __name__ == "__main__":
    unittest.main()
