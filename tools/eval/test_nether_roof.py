"""nether_roof.py on lines as a console writes them."""
import unittest

from nether_roof import read

LOG = """[10:00:00] [Server thread/INFO]: F-25c6j8: Echo asked again at tick 1000, the answer kept
[10:00:00] [Server thread/INFO]: Echo steps through the portal from overworld
[10:00:00] [Server thread/INFO]: Echo goal at 1 40 1: End: Fortress: Find a Nether fortress for blazes - Explore east for a fortress
[10:00:01] [Server thread/INFO]: F-25c6j8: Echo asked again at tick 2000, the answer kept
[10:00:01] [Server thread/INFO]: Echo goal at 1 41 1: End: Fortress: no progress here for a while - climb away from here: clear 1, 43, 1 by hand
[10:00:02] [Server thread/INFO]: F-25c6j8: Echo asked again at tick 5000, the answer kept
[10:00:02] [Server thread/INFO]: Echo goal at 1 123 1: End: Fortress: no progress here for a while - climb away from here: step aside
[10:00:09] [Server thread/INFO]: F-25c6j8: Echo asked again at tick 20000, the answer kept
[10:00:09] [Server thread/INFO]: Echo goal at 1 90 1: End: Fortress: Find a Nether fortress for blazes - Explore east for a fortress
[10:00:10] [Server thread/INFO]: F-25c4io: Echo goes for a stem for its pickaxe in the Nether: none held, 64 stone, 15 sticks, 0 planks, 0 logs at 1, 90, 1: Walk to logs at 9, 90, 1 (tick 21000)
"""
MADE = """[10:00:11] [Server thread/INFO]: Echo native_craft COMPLETED [Craft stone pickaxe] (tick 21200)
[10:00:11] [Server thread/INFO]: F-25c4io: Echo has its pickaxe, 200 ticks after it went for a stem; its clock stood still for 0 more
"""


class NetherRoof(unittest.TestCase):
    def one(self, text, total=30000):
        return read(text.splitlines(), total, ['Echo'])['Echo']

    def test_the_time_under_the_roof_is_one_long_stay(self):
        echo = self.one(LOG + MADE)
        self.assertEqual((echo['roof'], echo['stays']), (15000, [15000]))
        self.assertEqual(echo['lacks'], dict(made=1, died=0, back=0, open=0))
        self.assertEqual(echo['lack'], 21200 - 2000)
        self.assertEqual([t['how'] for t in echo['trips']], ['made'])

    def test_a_death_soon_after_a_stem_trip_is_told_with_it(self):
        soon = self.one(LOG + MADE + '[10:00:12] [Server thread/INFO]: Echo died at 1, 90, 1 (tick 21500)\n')
        late = self.one(LOG + MADE + '[10:00:12] [Server thread/INFO]: Echo died at 1, 90, 1 (tick 22500)\n')
        self.assertEqual((soon['trips'][0]['died'], late['trips'][0]['died']), (21500, None))
        on_it = self.one(LOG + '[10:00:12] [Server thread/INFO]: Echo died at 1, 90, 1 (tick 21500)\n')
        self.assertEqual((on_it['trips'][0]['how'], on_it['lacks']['died']), ('died', 1))

    def test_back_over_here_nothing_counts(self):
        echo = self.one(LOG + '[10:00:12] [Server thread/INFO]: Echo steps through the portal from the_nether (tick 22000)\n')
        self.assertEqual((echo['nether'], echo['lacks']['back']), (21000, 1))


if __name__ == '__main__':
    unittest.main()
