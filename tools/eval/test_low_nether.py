"""low_nether.py's own checks: the two lines read, the end counted, the mark as the lead set it."""
import unittest

import low_nether as low

HEAD = '[05:55:09] [Server thread/INFO]: '
HOME = 'End: Fortress: Back through the portal for food - Walk to the portal'
SEARCH = 'End: Fortress: Find a Nether fortress for blazes - Explore north for a fortress (tried elsewhere 2 times)'


def begun(who, health, off, tick):
    return HEAD + "F-25c6i17c: %s low and can't heal: health %s, food 17, to eat 0, portal %s blocks off, rods 0, now: End: Fortress: fight back - Fight magma cube (tick %d)\n" % (who, health, off, tick)


def ended(who, how, ticks, first, tick):
    return HEAD + 'F-25c6i17c: %s no longer so: %s after %d ticks, health 0.0, food -1, first: %s (tick %d)\n' % (who, how, ticks, first, tick)


def spell(first, dies, off=100, health=8.0, ticks=500):
    return {'run': '', 'player': 'Sol', 'health': health, 'food': 17, 'off': off, 'rods': 0, 'tick': 1, 'end': 'dead' if dies else 'out', 'ticks': ticks, 'first': first}


class LowNether(unittest.TestCase):
    def test_the_two_lines_make_a_spell(self):
        found = low.spells([begun('Sol', '9.1', 83, 100), 'other\n', begun('Echo', '5.0', 'unknown', 120), ended('Sol', 'dead', 700, SEARCH, 800)])
        self.assertEqual(['Sol', 'Echo'], [s['player'] for s in found])
        self.assertEqual(('dead', 700, 'search', 83), tuple(found[0][k] for k in ('end', 'ticks', 'first', 'off')))
        self.assertEqual((None, None), (found[1]['end'], found[1]['off']), 'no end seen, no portal known')

    def test_what_a_step_is_about(self):
        self.assertEqual(['home', 'search', 'food', 'nothing', 'other'], [low.kind(s) for s in (
            HOME, SEARCH, 'End: Prepare: hurt and out of food - Explore east for animals', 'nothing', 'End: Fortress: inventory full - Drop surplus gravel')])

    def test_a_death_long_after_is_not_the_spells(self):
        self.assertTrue(low.dead(spell('search', True, ticks=2400)))
        self.assertFalse(low.dead(spell('search', True, ticks=2401)))

    def test_the_mark(self):
        met, words = low.mark([spell('search', True)] * 8 + [spell('search', False)] * 2 + [spell('home', False)] * 9 + [spell('home', True)])
        self.assertTrue(met, words)
        self.assertFalse(low.mark([spell('search', True)] * 2 + [spell('home', False)] * 2)[0], 'too few')
        self.assertFalse(low.mark([spell('search', True)] * 5)[0], 'nobody went home')

    def test_only_like_distances_are_compared(self):
        # All the deaths far from the portal and all who went home near it: distance tells it all, so nothing is shown.
        found = [spell('search', True, 300)] * 10 + [spell('home', False, 20)] * 10
        self.assertIsNone(low.stratified_p(found))
        self.assertFalse(low.mark(found)[0])
        one_band = low.stratified_p([spell('search', True)] * 3 + [spell('home', False)] * 3)
        self.assertAlmostEqual(1 / 20, one_band)

    def test_under_six_is_not_in_the_mark(self):
        self.assertFalse(low.mark([spell('search', True, health=5.0)] * 9 + [spell('home', False, health=5.0)] * 9)[0])


if __name__ == '__main__':
    unittest.main()
