"""python3 -I tools/corpus/test_scene_history.py"""
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import scene_history  # noqa: E402

VERDICT = ('<!-- 2026-12-01T00:00:00Z {0} -->\nConfirmed (blocks): 1 — a-1-kindred-10 (branch failed 2 of 3, main passed 3 of 3)\n'
           'Cleared: 1 — b-2-echo-20 (branch failed 3 of 3, main passed 1 of 3); c-3 was not run\n')


class SceneHistory(unittest.TestCase):
    def test_mains_passes_are_turned_into_fails(self):
        self.assertEqual({'a-1-kindred-10': (2, 3, 0, 3), 'b-2-echo-20': (3, 3, 2, 3)}, scene_history.confirms(VERDICT))

    def test_gates_add_up_and_one_can_be_left_out(self):
        with tempfile.TemporaryDirectory() as folder:
            for gate in ('111', '222', '333'):
                with open(os.path.join(folder, gate + '.md'), 'w', encoding='utf-8') as f:
                    f.write(VERDICT.format(gate))
            self.assertIn('| b-2-echo-20 | 3 | 6 of 9 (67%) | 9 of 9 (100%) |', scene_history.table(scene_history.read(folder)))
            self.assertIn('| b-2-echo-20 | 2 | 4 of 6 (67%) | 6 of 6 (100%) |', scene_history.table(scene_history.read(folder, ['222'])))

    def test_the_table_says_it_clears_nothing(self):
        self.assertIn('It clears nothing by itself', scene_history.table({}))

    def test_the_section_written_by_hand_is_kept(self):
        with tempfile.TemporaryDirectory() as folder:
            path = os.path.join(folder, 'table.md')
            self.assertEqual('', scene_history.kept(path))
            with open(path, 'w', encoding='utf-8') as f:
                f.write('# old table\n' + scene_history.BY_HAND + '\nmine\n')
            self.assertEqual(scene_history.BY_HAND + '\nmine\n', scene_history.kept(path))


if __name__ == '__main__':
    unittest.main()
