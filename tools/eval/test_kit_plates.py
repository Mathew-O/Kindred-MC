"""kit_plates.py on lines written here: which plate counts for F-25c6k7c, and what a bare crossing is."""
import unittest

import kit_plates as K

KIT = "Sol goal at 1 2 3: End: Prepare: The Nether trip's kit: iron chestplate - Craft iron chestplate"
IRON = "Sol goal at 1 2 3: Iron: Craft iron chestplate - Craft iron chestplate"
MADE = "Sol native_craft COMPLETED [Craft iron chestplate]"
DIED = "Sol died at 1, 2, 3: Sol was slain by Zombie"


def cross(armour, food="none"):
    return (f"Sol steps through the portal from overworld: food 20, saturation 0.0, food held {food} (F-25c6j), health 20.0, "
            f"armour {1 if armour else 0} piece(s) {armour} point(s), pickaxes none, shield none (E-40u)")


def read(*lines):
    return K.summary(K.rows(list(lines), ["Sol"]))


class KitPlates(unittest.TestCase):
    def test_only_a_plate_at_prepare_after_a_death_is_the_mark(self):
        s = read((0, KIT), (1, MADE), (10, DIED), (20, IRON), (21, MADE), (30, KIT), (31, MADE))
        self.assertEqual((1, 1, 1), (s["plates in a first life"], s["plates at the Iron stage after a death"], s["plates at Prepare after a death"]))

    def test_a_bare_crossing_its_food_and_its_end(self):
        s = read((0, DIED), (24000, cross(0)), (30000, DIED), (54000, cross(0, "2 beef")), (60001, DIED), (70000, cross(6)), (70100, DIED))
        self.assertEqual(2, s["bare crossings"])
        self.assertEqual(1, s["of them dead within five minutes"], "6,000 ticks counts, 6,001 does not, nor an armoured one")
        self.assertEqual(1, s["of them with no food held"])
        self.assertEqual(20.0, s["median minutes from the death"])

    def test_home_again_ends_the_trip(self):
        back = cross(0).replace("from overworld", "from the_nether")
        self.assertEqual(0, read((0, cross(0)), (100, back), (200, DIED))["of them dead within five minutes"])

    def test_the_changes_own_line_and_the_give_up(self):
        s = read((5, "F-25c6k7c: Sol keeps on for an iron chestplate where it was given up before: 10 minutes since its death"),
                 (6, "Sol: its iron chestplate's iron has stalled; goes on without, for the Nether trip: an iron chestplate (F-25c6k7)"))
        self.assertEqual((1, 1), (s["kept on where it was given up before"], s["given up by its own clock"]))


if __name__ == "__main__":
    unittest.main()
