import unittest

import green_rate as g


class GreenRateTest(unittest.TestCase):
    def test_what_can_alter_the_game(self):
        for path in ('companion-core/src/main/java/A.java', 'companion-server-adapter/src/gametest/java/B.java', 'build.gradle', 'gradle/wrapper/x.jar',
                     'companion-server-adapter/src/main/resources/fabric.mod.json', 'release-manifest.json'):
            self.assertTrue(g.touches_game(['docs/a.md', path]), path)
        self.assertFalse(g.touches_game(['docs/a.md', 'tools/eval/score.py', 'dashboard/src/Research.tsx', '.github/workflows/build.yml']))

    def test_no_known_file_is_never_read_as_no_game_code(self):
        self.assertTrue(g.touches_game([]))

    def test_the_two_rates_are_counted_apart(self):
        firsts = [{'run': 1, 'failed': []}, {'run': 2, 'failed': ['x', 'y']}, {'run': 3, 'failed': ['x']}, {'run': 4, 'failed': []}]
        s = g.summary(firsts, {1: ['a.md'], 2: ['b.md'], 3: ['C.java'], 4: []})
        self.assertEqual((s['all']['runs'], s['all']['green']), (4, 2))
        self.assertEqual((s['noGameCode']['runs'], s['noGameCode']['green']), (2, 1))
        self.assertEqual(s['redWithNoGameCode'], {'x': 1, 'y': 1})


if __name__ == '__main__':
    unittest.main()
