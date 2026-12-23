import contextlib
import importlib.util
import io
import json
from pathlib import Path
import subprocess
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('train', Path(__file__).with_name('train.py'))
train = importlib.util.module_from_spec(spec)
spec.loader.exec_module(train)

LIST = 'companion-server-adapter/src/gametest/resources/fabric.mod.json'


class TrainTest(unittest.TestCase):
    """Each in a repository of its own, with a real merge that stops on a real conflict."""

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.git('init', '-q', '-b', 'main')

    def git(self, *args, ok=True):
        done = subprocess.run(['git', '-C', str(self.root), '-c', 'user.name=T', '-c', 'user.email=t@example.invalid', '-c', 'commit.gpgsign=false', *args],
                              capture_output=True, text=True)
        if ok and done.returncode:
            raise AssertionError(done.stderr + done.stdout)
        return done.stdout

    def commit(self, name, text):
        p = self.root / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(text, encoding='utf-8')
        self.git('add', '-A')
        self.git('commit', '-q', '-m', 'c')

    def conflict(self, name, base, ours, theirs):
        """A merge of {@code theirs} into {@code ours}, stopped on {@code name}."""
        self.commit(name, base)
        self.git('checkout', '-q', '-b', 'member')
        self.commit(name, theirs)
        self.git('checkout', '-q', 'main')
        self.commit(name, ours)
        self.start = self.git('rev-parse', 'HEAD').strip()
        self.git('merge', '-q', '--no-ff', 'member', ok=False)
        self.assertIn('<<<<<<<', (self.root / name).read_text(encoding='utf-8'))
        return self.root / name

    def run_main(self, *args):
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = train.main(['--root', str(self.root), *args])
        return code, json.loads(out.getvalue())

    def test_checklist_lines_beside_rows_are_kept(self):
        # Train 59, #825 beside #824: a settling by rows alone dropped all four checklist lines.
        base = '| F-25c6n4 | Done | x |\n\ntext\n\n- [x] F-25c6n4 — done\n'
        item = '- [ ] F-25c6n{0} — new\n'
        p = self.conflict(train.TRACKER, base,
                          base.replace('\n\ntext', '\n| F-25c6n5c | Open | a |\n\ntext') + item.format('5c'),
                          base.replace('\n\ntext', '\n| F-25c6n6 | Open | b |\n| F-25c6n7 | Open | c |\n\ntext') + item.format(6) + item.format(7))
        self.assertEqual((0, {'settled': [train.TRACKER]}), self.run_main('resolve'))
        self.assertEqual('| F-25c6n4 | Done | x |\n| F-25c6n5c | Open | a |\n| F-25c6n6 | Open | b |\n| F-25c6n7 | Open | c |\n\ntext\n\n'
                         '- [x] F-25c6n4 — done\n- [ ] F-25c6n5c — new\n- [ ] F-25c6n6 — new\n- [ ] F-25c6n7 — new\n', p.read_text(encoding='utf-8'))
        self.assertEqual('', self.git('diff', '--name-only', '--diff-filter=U'))

    def test_rows_go_in_id_order(self):
        base = '| F-25c6k3 | Done | x |\n'
        p = self.conflict(train.TRACKER, base, base + '| F-25c6k7 | Open | a |\n', base + '| F-25c6k4 | Open | b |\n| F-25c6k4a | Open | c |\n| F-25c6k10 | Open | d |\n')
        self.assertEqual(0, self.run_main('resolve')[0])
        self.assertEqual(['F-25c6k3', 'F-25c6k4', 'F-25c6k4a', 'F-25c6k7', 'F-25c6k10'], [l.split(' | ')[0][2:] for l in p.read_text().splitlines()])

    def test_each_row_from_the_side_that_changed_it(self):
        p = self.conflict(train.TRACKER, '| F-1 | Open | x |\n| F-2 | Open | x |\n', '| F-1 | Done | x |\n| F-2 | Open | x |\n', '| F-1 | Open | x |\n| F-2 | Done | x |\n')
        self.assertEqual(0, self.run_main('resolve')[0])
        self.assertEqual('| F-1 | Done | x |\n| F-2 | Done | x |\n', p.read_text())

    def test_a_row_both_sides_changed_is_left_untouched(self):
        p = self.conflict(train.TRACKER, '| F-1 | Open | x |\n', '| F-1 | Done | x |\n', '| F-1 | Parked | x |\n')
        before = p.read_text()
        code, said = self.run_main('resolve')
        self.assertEqual((1, True, before), (code, 'both sides changed' in said['left'], p.read_text()))

    def test_a_line_of_no_known_kind_is_left_untouched(self):
        p = self.conflict(train.TRACKER, 'a\n', 'some words\n', '| F-1 | Open | x |\n')
        before = p.read_text()
        code, said = self.run_main('resolve')
        self.assertEqual((1, True, before), (code, 'some words' in said['left'], p.read_text()))

    def test_code_is_never_settled(self):
        code, said = (self.conflict('A.java', 'a\n', 'b\n', 'c\n'), self.run_main('resolve'))[1]
        self.assertEqual((1, 'A.java: no rule for this file'), (code, said['left']))

    def test_lists_keep_both_sides_entries_once(self):
        text = '{{\n  "gametest": [\n    "A"{}\n  ]\n}}\n'
        p = self.conflict(LIST, text.format(''), text.format(',\n    "B",\n    "C"'), text.format(',\n    "C",\n    "D"'))
        self.assertEqual(0, self.run_main('resolve')[0])
        self.assertEqual(['A', 'B', 'C', 'D'], json.loads(p.read_text())['gametest'])

    def test_the_reach_table_entry_by_entry(self):
        write = lambda d: json.dumps(d, indent=1) + '\n'
        base = {'detached': ['a'], 'nether': {'m': [49, 21]}}
        p = self.conflict(train.REACH, write(base), write({'detached': ['a', 'c'], 'nether': {'m': [49, 32]}}),
                          write({'detached': ['a', 'b'], 'nether': {'k': [68, 32], 'm': [49, 21]}}))
        self.assertEqual(0, self.run_main('resolve')[0])
        self.assertEqual(write({'detached': ['a', 'b', 'c'], 'nether': {'k': [68, 32], 'm': [49, 32]}}), p.read_text())

    def test_a_reach_entry_both_sides_changed_is_left(self):
        write = lambda n: json.dumps({'nether': {'m': [49, n]}}, indent=1) + '\n'
        self.conflict(train.REACH, write(21), write(32), write(40))
        self.assertEqual(1, self.run_main('resolve')[0])

    def test_steps_passes_a_merge_that_keeps_every_line(self):
        self.conflict(train.TRACKER, '| F-1 | Done | x |\n', '| F-1 | Done | x |\n| F-2 | Open | x |\n', '| F-1 | Done | x |\n| F-3 | Open | x |\n')
        self.run_main('resolve')
        self.git('commit', '-q', '-m', 'Train 1: merge #2')
        self.assertEqual((0, {'merges': 1, 'different': []}), self.run_main('steps', self.start))

    def test_steps_names_a_line_a_merge_lost(self):
        p = self.conflict(train.TRACKER, 'a\n', 'a\n- [ ] F-1 — ours\n', 'a\n- [ ] F-2 — theirs\n- [ ] F-3 — theirs\n')
        p.write_text('a\n- [ ] F-2 — theirs\n', encoding='utf-8')
        self.git('add', '-A')
        self.git('commit', '-q', '-m', 'Train 1: merge #2')
        code, said = self.run_main('steps', self.start)
        self.assertEqual(1, code)
        self.assertEqual([[train.TRACKER, '+', '- [ ] F-3 — theirs']], said['different'][0]['missing'])
        self.assertEqual([[train.TRACKER, '-', '- [ ] F-1 — ours']], said['different'][0]['not_its_own'])

    def stacked(self, first, second):
        """Two members, the second holding the first's early work and main; main moved on, both merged. Returns the train's start."""
        self.commit('a.txt', 'base\n')
        self.git('checkout', '-q', '-b', 'first')
        self.commit('b.txt', first)
        self.git('checkout', '-q', '-b', 'second')
        self.commit('c.txt', 'second\n')
        self.git('checkout', '-q', 'main')
        self.commit('b.txt' if second else 'd.txt', second or 'main\n')
        start = self.git('rev-parse', 'HEAD').strip()
        for member in ('first', 'second'):
            self.git('checkout', '-q', member)
            self.git('merge', '-q', '--no-ff', '-X', 'ours', '-m', 'main in', 'main')
        self.git('checkout', '-q', 'main')
        self.git('merge', '-q', '--no-ff', '-m', 'one', 'first')
        self.git('merge', '-q', '--no-ff', '-X', 'ours', '-m', 'two', 'second')
        self.assertEqual(2, len(self.git('merge-base', '--all', 'HEAD^1', 'HEAD^2').split()))
        return start

    def test_steps_measures_a_member_that_holds_an_earlier_one_from_all_its_bases(self):
        # Train 61, #862 with #834's early work and main in it: from one base alone, #834's lines read as lost.
        start = self.stacked('first\n', None)
        self.assertEqual((0, {'merges': 2, 'different': []}), self.run_main('steps', start))

    def test_steps_still_names_a_line_lost_from_such_a_member(self):
        start = self.stacked('first\n', None)
        (self.root / 'c.txt').write_text('')
        self.git('commit', '-q', '-a', '--amend', '--no-edit')
        code, out = self.run_main('steps', start)
        self.assertEqual((1, [['c.txt', '+', 'second']]), (code, out['different'][0]['missing']))

    def test_steps_does_not_pass_a_member_whose_bases_conflict(self):
        start = self.stacked('first\n', 'other\n')
        code, out = self.run_main('steps', start)
        self.assertEqual((1, 'two'), (code, out['different'][-1]['subject']))
        self.assertIn('by hand', out['different'][-1]['unmeasured'])

    def test_steps_with_no_merges_is_no_pass(self):
        self.commit('a', 'a\n')
        self.assertEqual(1, self.run_main('steps', 'HEAD')[0])


if __name__ == '__main__':
    unittest.main()
