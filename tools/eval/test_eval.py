import contextlib
import importlib.util
import io
import json
from pathlib import Path
import shutil
import sys
import tarfile
import tempfile
import unittest
from types import SimpleNamespace
from unittest import mock

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))


def load(name):
    spec = importlib.util.spec_from_file_location(name, HERE / (name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


score = load('score')
compare = load('compare')
run = load('run')


def death(cause, light=15, hunger=20, stage='Iron: Mine iron ore'):
    return {'cause': cause, 'light': light, 'hunger': hunger, 'stage': stage}


class DeathKindTest(unittest.TestCase):
    def test_01_lava_drowning_and_fall_by_cause(self):
        self.assertEqual('lava', score.death_kind(death('Kindred tried to swim in lava')))
        self.assertEqual('lava', score.death_kind(death('Kindred discovered the floor was lava')))
        self.assertEqual('drowning', score.death_kind(death('Echo drowned')))
        self.assertEqual('fall', score.death_kind(death('Sol fell from a high place')))

    def test_02_the_drowned_mob_is_not_drowning(self):
        self.assertEqual('dark melee', score.death_kind(death('Sol was slain by Drowned', light=0)))

    def test_03_starving_with_a_mob_near_comes_before_cornered(self):
        self.assertEqual('starving with a mob near',
                         score.death_kind(death('Sol was slain by Zombie', hunger=4, stage='Iron: fight back - Back off from zombie')))

    def test_04_cornered_is_a_mob_death_while_backing_off(self):
        self.assertEqual('cornered', score.death_kind(death('Sol was shot by Skeleton', stage='Iron: fight back - Back off from skeleton')))
        self.assertEqual('cornered', score.death_kind(death('Echo was slain by Zombie', stage='End: Prepare: Take cover from zombie')))

    def test_05_dark_melee_is_a_close_mob_in_the_dark(self):
        self.assertEqual('dark melee', score.death_kind(death('Echo was slain by Spider', light=3)))
        self.assertEqual('other', score.death_kind(death('Echo was slain by Spider', light=12)))

    def test_06_a_ranged_mob_in_the_dark_is_not_melee(self):
        self.assertEqual('other', score.death_kind(death('Kindred was shot by Skeleton', light=0)))

    def test_07_every_rule_names_a_listed_kind(self):
        self.assertEqual(score.DEATH_KINDS[-1], 'other')
        self.assertEqual(len(set(score.DEATH_KINDS)), len(score.DEATH_KINDS))


class StuckKindTest(unittest.TestCase):
    def test_01_water_loop(self):
        lines = ['Sol goal at 1 2 3: Iron: Climb toward water: out from under the water'] * 4
        self.assertEqual('water loop', score.stuck_kind(lines))

    def test_02_no_walkable_route_counts_blocked_lines_only(self):
        blocked = ['Echo native_goto BLOCKED: No walkable route toward 1, 2, 3 [Walk into the portal]'] * 3
        self.assertEqual('no walkable route', score.stuck_kind(blocked))
        self.assertEqual('other', score.stuck_kind(['No route from 1, 2, 3 toward 4, 5, 6 (expanded 6000)'] * 5))

    def test_03_the_same_refusal_its_numbers_aside(self):
        lines = ['Echo native_goto refused: Goto target is too far for one route [Walk to %d, 64, 0]' % x for x in range(3)]
        self.assertEqual('refused target repeated', score.stuck_kind(lines))

    def test_04_different_refusals_are_not_a_repeat(self):
        lines = ['Echo native_goto refused: a', 'Echo native_goto refused: b', 'Echo native_goto refused: c']
        self.assertEqual('other', score.stuck_kind(lines))

    def test_05_hole_or_pit_and_hemmed_in(self):
        self.assertEqual('hole or pit', score.stuck_kind(['Sol goal at 0 0 0: Wood: Climb toward the surface for food: pillar up'] * 3))
        self.assertEqual('hemmed in', score.stuck_kind(['Kindred goal at 0 0 0: End: Nether: no way on from here - Climb to find another way'] * 3))

    def test_06_most_matches_win_and_too_few_is_other(self):
        lines = ['x out from under the water'] * 3 + ['y BLOCKED: No walkable route toward 1, 1, 1'] * 5
        self.assertEqual('no walkable route', score.stuck_kind(lines))
        self.assertEqual('other', score.stuck_kind(['x out from under the water'] * (score.STUCK_LEAST - 1)))

    def test_06b_quiet_work_only_where_no_failure_rule_holds(self):
        waits = ['Sol native_wait COMPLETED [Wait for daylight]'] * 9
        self.assertEqual('waiting for daylight or a teammate', score.stuck_kind(waits))
        blocked = ['Sol native_goto BLOCKED: No walkable route toward 1, 2, 3 [Walk]'] * 3
        self.assertEqual('no walkable route', score.stuck_kind(waits + blocked))
        self.assertEqual('mining for a find', score.stuck_kind(['Echo goal at 1 2 3: Iron: Mine iron ore (2/18) - Branch mine for iron: clear 4, 5, 6'] * 3))

    def test_06c_the_same_step_over_and_over_is_a_busy_loop(self):
        table = ['Echo native_place COMPLETED [Place a crafting table]', 'Echo native_break COMPLETED [Pick up the crafting table]']
        self.assertEqual('busy-work loop', score.stuck_kind(table * score.BUSY_LEAST))
        self.assertEqual('other', score.stuck_kind(table * (score.BUSY_LEAST - 1)))

    def test_07_a_spell_reads_its_players_lines_before_the_watchdog(self):
        log = '\n'.join(['[10:00:00] [Server thread/INFO]: Evaluation run: /tick sprint 100'] +
                        ['[10:00:01] [Server thread/INFO]: Sol goal at 0 0 0: Wood: no way on from here - wait'] * 3 +
                        ['[10:00:01] [Server thread/INFO]: Echo goal at 0 0 0: Wood: out from under the water'] * 3 +
                        ['[10:00:02] [Server thread/INFO]: Goal made no progress for 3600 ticks near 5, 6, 7; trying 8, 6, 7 (attempt 1)'])
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / 'console.txt'
            p.write_text(log, encoding='utf-8')
            found = score.stuck_kinds_of(p, {'Sol': {'stuck': [{'tick': 50, 'x': 5, 'y': 6, 'z': 7}]}, 'Echo': {'stuck': []}})
        self.assertEqual({'Sol': ['hemmed in'], 'Echo': []}, found)

    def test_08_a_spell_with_no_watchdog_line_is_placed_by_its_tick(self):
        log = '\n'.join(['[10:00:00] [Server thread/INFO]: Evaluation run: /tick sprint 24000'] +
                        ['[10:00:10] [Server thread/INFO]: Sol goal at 0 0 0: Wood: Climb toward the surface: step up'] * 3 +
                        ['[10:01:00] [Server thread/INFO]: Sol goal at 0 0 0: Wood: out from under the water'] * 3 +
                        ['[10:02:00] [Server thread/INFO]: Evaluation run: thinking at tick 12000: 1 slices'])
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / 'console.txt'
            p.write_text(log, encoding='utf-8')
            found = score.stuck_kinds_of(p, {'Sol': {'stuck': [{'tick': 2000, 'x': 1, 'y': 1, 'z': 1}]}})
        self.assertEqual({'Sol': ['hole or pit']}, found)


def summary(name, rows):
    """A summary with one seed a row: (seed, furthest index, deaths an hour, stuck minutes, iron pickaxe minutes or None)."""
    per_seed = {}
    for seed, furthest, deaths, stuck, pickaxe in rows:
        minutes = {} if pickaxe is None else {'iron_pickaxe': pickaxe}
        per_seed[seed] = {'teamFurthestIndex': furthest, 'teamDeathsPerHour': deaths, 'ticksRun': 144000,
                          'players': {'Kindred': {'stuckMinutes': stuck, 'minutesTo': minutes}}}
    return {'build': name, 'seeds': sorted(per_seed), 'perSeed': per_seed}


class PairedTest(unittest.TestCase):
    def test_01_sign_test_is_exact_and_two_sided(self):
        self.assertEqual(1.0, compare.sign_test(0, 0))
        self.assertAlmostEqual(2 / 1024 * 11, compare.sign_test(9, 1))
        self.assertAlmostEqual(2 / 1024, compare.sign_test(10, 0))
        self.assertEqual(1.0, compare.sign_test(5, 5))

    def test_02_bootstrap_interval_holds_the_median_and_is_repeatable(self):
        diffs = [-3, -2, -2, -1, 0, 1, -4, -2, -3, -1]
        lo, hi = compare.bootstrap(diffs)
        self.assertLessEqual(lo, -2)
        self.assertGreaterEqual(hi, -2)
        self.assertEqual((lo, hi), compare.bootstrap(diffs))

    def test_03_fewer_stuck_minutes_count_as_helped(self):
        a = summary('A', [(str(s), 5, 1.0, 30, 20) for s in range(10)])
        b = summary('B', [(str(s), 5, 1.0, 30 - (s < 8) * 6, 20) for s in range(10)])
        r = compare.paired(a, b, a['seeds'], 'stuckMinutes', 'fewer')
        self.assertEqual((8, 0, 2), (r['helped'], r['hurt'], r['same']))
        self.assertEqual(-6, r['median'])

    def test_04_a_portal_reached_counts_as_more(self):
        a = summary('A', [(str(s), 5, 1.0, 0, 20) for s in range(10)])
        b = summary('B', [(str(s), 6 if s < 3 else 5, 1.0, 0, 20) for s in range(10)])
        r = compare.paired(a, b, a['seeds'], 'portal', 'more')
        self.assertEqual((3, 0), (r['helped'], r['hurt']))

    def test_05_a_stage_not_reached_counts_as_the_runs_length(self):
        a = summary('A', [('1', 3, 0, 0, None)])
        self.assertEqual(120.0, compare.per_seed_value(a, '1', 'ironPickaxe'))

    def test_06_an_old_summary_md_gives_furthest_deaths_and_stuck(self):
        text = ('Runs: 1 seeds (101), EARNED. Scenario: goal=nether; ticks=144000.\n'
                '| 101 | 144000 | portal_lit | 1.5 | Kindred: portal_lit, 0, 2, 1/1, 1, 100%, 1; Sol: iron_ingot, 1, 1 |\n')
        s = compare.from_markdown(text, 'e40a10-x')
        self.assertEqual(['101'], s['seeds'])
        self.assertEqual((6, 1.5), (s['perSeed']['101']['teamFurthestIndex'], s['perSeed']['101']['teamDeathsPerHour']))
        self.assertEqual(9, compare.per_seed_value(s, '101', 'stuckMinutes'))
        self.assertIsNone(compare.per_seed_value(s, '101', 'ironPickaxe'))
        self.assertEqual(['goal=nether; ticks=144000'], s['scenarios'])



class FreeSwitchTest(unittest.TestCase):
    """A run with free travel or free items allowed is never earned, and no comparison (no ladder step) counts it."""

    def run_dir(self, root, policy):
        folder = Path(root) / 'b' / '101'
        folder.mkdir(parents=True)
        result = {'scenario': 'goal=nether; ticks=1200', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 1200,
                  'ticksRun': 1200, 'complete': True, 'policy': policy,
                  'players': {'Kindred': {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0}}}
        (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
        return folder.parent

    def test_01_teleport_allowed_is_staged_and_named(self):
        with tempfile.TemporaryDirectory() as root:
            s = score.score(self.run_dir(root, {'teleport': True, 'freeItems': False}), use_metrics=False)
        self.assertEqual(['staged'], s['kinds'])
        self.assertEqual({'101': ['teleport']}, s['freeSwitches'])
        self.assertIn('Seed 101 ran with teleport allowed: not earned', score.markdown(s))

    def test_02_both_forbidden_stays_earned(self):
        with tempfile.TemporaryDirectory() as root:
            s = score.score(self.run_dir(root, {'teleport': False, 'freeItems': False}), use_metrics=False)
        self.assertEqual(['earned'], s['kinds'])
        self.assertEqual({}, s['freeSwitches'])

    def test_03_the_comparison_refuses_a_run_with_free_items(self):
        a = {'build': 'A', 'seeds': ['101'], 'freeSwitches': {}}
        b = {'build': 'B', 'seeds': ['101'], 'freeSwitches': {'101': ['freeItems']}}
        self.assertEqual([], compare.free_runs(a))
        self.assertEqual(['B seed 101 (freeItems)'], compare.free_runs(b))

class NightsMeasureTest(unittest.TestCase):
    """E-70a: chunk-loads and chunk-minutes per game hour, and deaths and stuck minutes per game day as well as per hour."""

    def test_01_chunks_per_hour_and_deaths_per_day(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '101'
            folder.mkdir(parents=True)
            p = {'stages': {}, 'deaths': [{'tick': 10, 'cause': 'Kindred was slain by Zombie'}], 'deathsNotListed': 0,
                 'stuck': [{'tick': 5, 'x': 0, 'y': 0, 'z': 0, 'attempt': 1}], 'tokens': 0, 'chunkLoads': 600, 'chunkMinutes': 1734.0}
            result = {'scenario': 'goal=nether; ticks=144000', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 144000,
                      'ticksRun': 144000, 'complete': True, 'days': 8.0, 'players': {'Kindred': p}}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        seed = s['perSeed']['101']
        self.assertEqual(300.0, seed['players']['Kindred']['chunkLoadsPerHour'])
        self.assertEqual(867.0, seed['teamChunkMinutesPerHour'])
        self.assertEqual(8.0, seed['days'])
        self.assertEqual(0.12, seed['teamDeathsPerDay'])
        self.assertEqual(0.38, seed['teamStuckMinutesPerDay'])
        text = score.markdown(s)
        self.assertIn('| Chunk-loads a game hour, the team | 300.0', text)
        self.assertIn('| Deaths a game day, the team | 0.12', text)

    def test_02_an_older_file_has_none_of_them(self):
        with tempfile.TemporaryDirectory() as root:
            s = score.score(FreeSwitchTest().run_dir(root, {}), use_metrics=False)
        self.assertNotIn('days', s['team'])
        self.assertNotIn('Chunk-loads', score.markdown(s))


class FactionsSettingsTest(unittest.TestCase):
    """F-34h: --factions KEY=VALUE written as the run's config/kindred/factions.properties, a staged condition."""
    class Done:
        returncode = 0

    def test_01_the_keys_are_the_servers_own(self):
        java = (HERE.parent.parent / 'companion-core' / 'src' / 'main' / 'java' / 'dev' / 'kindred' / 'core' / 'factions'
                / 'FactionSettings.java').read_text(encoding='utf-8')
        import re
        body = java[java.index('public Map<String, String> properties()'):]
        body = body[:body.index('return out;')]
        self.assertEqual(tuple(re.findall(r'out\.put\("(\w+)"', body)), run.FACTION_KEYS)

    def test_02_settings_parsed_in_order_and_refused_when_not_understood(self):
        self.assertEqual(run.factions_settings(['border=400', ' spawnExclusion = 96 ']), {'border': 400, 'spawnExclusion': 96})
        self.assertEqual(list(run.factions_settings(['spawnExclusion=96', 'border=400'])), ['spawnExclusion', 'border'])
        self.assertEqual(run.factions_settings([]), {})
        for bad in (['bordr=400'], ['border'], ['border=four'], ['border=4.5'], ['border=400', 'border=500']):
            with self.assertRaises(ValueError, msg=bad):
                run.factions_settings(bad)

    def test_03_the_file_as_an_operator_writes_it_and_the_result_says_it_was_read(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / '8675309'
            folder.mkdir()
            self.assertIsNone(run.write_factions(folder, {}))
            path = run.write_factions(folder, {'border': 400, 'spawnExclusion': 96})
            self.assertEqual(path, folder / 'config' / 'kindred' / 'factions.properties')
            lines = [l for l in path.read_text(encoding='utf-8').splitlines() if not l.startswith('#')]
            self.assertEqual(lines, ['border=400', 'spawnExclusion=96'])
            # The run ends: the file goes with the server's own files, its contents and whether it was read kept in run.json.
            (folder / 'console.txt').write_text('[Server thread/INFO]: World mode: Factions, for an evaluation run\n', encoding='utf-8')
            run.finish(folder, self.Done(), 0, factions={'border': 400, 'spawnExclusion': 96})
            info = json.loads((folder / 'run.json').read_text(encoding='utf-8'))
            self.assertEqual(info['factions'], {'border': 400, 'spawnExclusion': 96})
            self.assertEqual(info['factionsSettings'], 'read')
            self.assertFalse((folder / 'config').exists())

    def test_04_a_server_that_fell_back_to_the_defaults_is_said_so(self):
        self.assertEqual(run.factions_read('ERROR Factions settings could not be read from config/kindred/factions.properties; the rulebook\'s defaults apply',
                                           {'border': 400}), 'refused')
        self.assertEqual(run.factions_read('anything', {'border': 400}), 'read')
        self.assertIsNone(run.factions_read('anything', {}))
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / '101'
            folder.mkdir()
            run.finish(folder, self.Done(), 0)
            self.assertNotIn('factions', json.loads((folder / 'run.json').read_text(encoding='utf-8')))


class DifficultyTest(unittest.TestCase):
    """--difficulty writes one line of server.properties and one build.json field; unsaid, neither."""

    def properties(self, root, *difficulty):
        jar = Path(root) / 'stub.jar'
        jar.write_bytes(b'jar')
        folder = Path(root) / 'seed'
        with mock.patch.object(run, 'free_port', return_value=25565):
            run.prepare(folder, '101', jar, jar, jar, None, (), None, *difficulty)
        return (folder / 'server.properties').read_text(encoding='utf-8')

    def batch(self, root, *args):
        """main() up to its servers: the build.json it writes, and the difficulty its seeds would be prepared with."""
        jar = Path(root) / 'stub.jar'
        jar.write_bytes(b'jar')
        seen = []
        with mock.patch.object(sys, 'argv', ['run.py', '--jar', str(jar), '--name', 'b', '--seeds', '101', '--out', str(Path(root) / 'out'), *args]), \
                mock.patch.object(run, 'launcher', return_value=jar), mock.patch.object(run, 'fabric_api_jar', return_value=jar), \
                mock.patch.object(run, 'vanilla_server', return_value=jar), mock.patch.object(run.signal, 'signal'), \
                mock.patch.object(run, 'run_seeds', lambda given, *rest: seen.append(given.difficulty)), \
                contextlib.redirect_stdout(io.StringIO()):
            run.main()
        return json.loads((Path(root) / 'out' / 'b' / 'build.json').read_text(encoding='utf-8')), seen

    def test_01_unsaid_nothing_is_written(self):
        with tempfile.TemporaryDirectory() as root:
            self.assertEqual('\n'.join(['level-seed=101', 'level-name=world', 'server-port=25565', 'online-mode=false', 'view-distance=8',
                                        'simulation-distance=8', 'spawn-protection=0', 'max-players=16', 'motd=Kindred evaluation',
                                        'enable-command-block=false', 'sync-chunk-writes=false', '']), self.properties(root))
            record, seen = self.batch(root)
            self.assertNotIn('difficulty', record)
            self.assertEqual([None], seen)

    def test_02_each_value_is_written_and_recorded(self):
        for value in ('peaceful', 'easy', 'normal', 'hard'):
            with tempfile.TemporaryDirectory() as root:
                plain = self.properties(root)
                self.assertEqual(plain + 'difficulty=%s\n' % value, self.properties(root, value))
                record, seen = self.batch(root, '--difficulty', value)
                self.assertEqual(value, record['difficulty'])
                self.assertEqual([value], seen)

    def test_03_any_other_value_exits(self):
        for value in ('', 'Peaceful', '0', 'hardcore'):
            with tempfile.TemporaryDirectory() as root:
                with self.assertRaises(SystemExit, msg=value), contextlib.redirect_stderr(io.StringIO()):
                    self.batch(root, '--difficulty', value)


class ModelCapsTest(unittest.TestCase):
    """F-34h1: the voice's and the Chronicle's daily caps, by name, reach a server only where the model does."""
    CAPS = {'KINDRED_VOICE_DAILY_TOKENS': '60000', 'KINDRED_VOICE_PLAYER_DAILY_TOKENS': '10000',
            'KINDRED_CHRONICLE_DAILY_TOKENS': '0', 'KINDRED_CHRONICLE_PLAYER_DAILY_TOKENS': '0'}
    OTHERS = {'KINDRED_VOICE_API_KEY': 'not-a-key', 'KINDRED_CHRONICLE_BASE_URL': 'http://example.invalid',
              'KINDRED_VOICE': 'on', 'KINDRED_RESCUE': 'off'}

    def env(self, scenario):
        import os
        from unittest import mock
        with mock.patch.dict(os.environ, {**self.CAPS, **self.OTHERS, 'KINDRED_STRATEGIST': 'on'}, clear=False):
            return run.environment(scenario)

    def test_01_the_names_are_the_servers_own(self):
        java = (HERE.parent.parent / 'companion-server-adapter' / 'src' / 'main' / 'java' / 'dev' / 'kindred' / 'fabric'
                / 'StrategistBridge.java').read_text(encoding='utf-8')
        import re
        read = set(re.findall(r'tokensSetting\("(KINDRED_(?:VOICE|CHRONICLE)_\w+)"', java))
        self.assertEqual(read, set(run.MODEL_CAPS))

    def test_02_the_caps_pass_where_the_scenario_wants_the_model(self):
        for scenario in ('voice=on', 'strategist=on', 'goal=none; voice = on; ticks=100'):
            env = self.env(scenario)
            for name, value in self.CAPS.items():
                self.assertEqual(env.get(name), value, (scenario, name))
            self.assertEqual(env.get('KINDRED_STRATEGIST'), 'on')

    def test_03_and_nowhere_else(self):
        for scenario in ('goal=none', 'voice=off; strategist=off', ''):
            env = self.env(scenario)
            self.assertEqual([k for k in env if k.startswith('KINDRED_') and k != 'KINDRED_EVAL'], [], scenario)

    def test_04_every_other_kindred_setting_is_still_stripped(self):
        env = self.env('voice=on; strategist=on')
        for name in self.OTHERS:
            self.assertNotIn(name, env)

    def test_05_the_recorder_only_where_the_run_asks(self):
        import os
        from unittest import mock
        with mock.patch.dict(os.environ, {'KINDRED_EXPERIENCE': 'on'}, clear=False):
            self.assertNotIn('KINDRED_EXPERIENCE', run.environment('goal=none'))
            self.assertEqual(run.environment('goal=none', True)['KINDRED_EXPERIENCE'], 'on')


class KeepWorldTest(unittest.TestCase):
    """F-26d: --keep-world keeps the run's players' own saves beside its ground."""
    IDS = {'Kindred': 'c3eed6dc-3bd3-4239-85eb-cfc75047f22d', 'Sol': 'ddc070f5-3cb9-4e18-a639-41eff507547a',
           'Echo': 'df828ada-60b1-415f-8a3f-86a161d71c49', 'Stranger': '0b0c0ea5-0f1a-4783-b56e-b7f3e2107db5'}

    class Done:
        returncode = 0

    def seed(self, root, usercache=True):
        folder = Path(root) / '101'
        (folder / 'logs').mkdir(parents=True)
        (folder / 'world' / 'region').mkdir(parents=True)
        (folder / 'world' / 'region' / 'r.0.0.mca').write_bytes(b'region')
        (folder / 'world' / 'playerdata').mkdir()
        for uuid in self.IDS.values():
            (folder / 'world' / 'playerdata' / (uuid + '.dat')).write_bytes(b'save')
            (folder / 'world' / 'playerdata' / (uuid + '.dat_old')).write_bytes(b'old')
        players = {name: {} for name in ('Kindred', 'Sol', 'Echo')}
        (folder / 'logs' / 'eval-result.json').write_text(json.dumps({'ticksRun': 100, 'players': players}), encoding='utf-8')
        if usercache:
            cache = [{'name': name, 'uuid': uuid, 'expiresOn': 'x'} for name, uuid in self.IDS.items()]
            (folder / 'usercache.json').write_text(json.dumps(cache), encoding='utf-8')
        return folder

    def kept(self, folder):
        saves = folder / 'world-kept' / 'playerdata'
        return sorted(p.name for p in saves.iterdir()) if saves.is_dir() else []

    def test_01_one_save_for_each_player_in_the_result(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root)
            ok, ticks = run.finish(folder, self.Done(), 0, keep_world=True)
            self.assertTrue(ok)
            self.assertEqual(100, ticks)
            self.assertEqual(sorted(self.IDS[n] + '.dat' for n in ('Kindred', 'Sol', 'Echo')), self.kept(folder))
            self.assertTrue((folder / 'world-kept' / 'region' / 'r.0.0.mca').is_file())
            self.assertFalse((folder / 'world').exists())

    def test_02_without_the_usercache_every_save_is_kept(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root, usercache=False)
            run.finish(folder, self.Done(), 0, keep_world=True)
            self.assertEqual(sorted(uuid + '.dat' for uuid in self.IDS.values()), self.kept(folder))

    def test_03_no_saves_kept_without_keep_world(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root)
            run.finish(folder, self.Done(), 0)
            self.assertFalse((folder / 'world-kept').exists())
            self.assertFalse((folder / 'world').exists())

    def test_04_what_a_restart_needs_is_kept_too(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root)
            world = folder / 'world'
            (world / 'level.dat').write_bytes(b'level')
            (world / 'data').mkdir()
            (world / 'data' / 'raids.dat').write_bytes(b'raids')
            (world / 'kindred' / 'memory').mkdir(parents=True)
            (world / 'kindred' / 'memory' / 'Sol.json').write_text('{}', encoding='utf-8')
            (world / 'kindred' / 'mode.properties').write_text('mode=factions\n', encoding='utf-8')
            (world / 'kindred' / 'edits.properties').write_text('maxNativePlayers=8\n', encoding='utf-8')
            run.finish(folder, self.Done(), 0, keep_world=True)
            kept = folder / 'world-kept'
            self.assertEqual(b'level', (kept / 'level.dat').read_bytes())
            self.assertEqual(b'raids', (kept / 'data' / 'raids.dat').read_bytes())
            self.assertEqual('{}', (kept / 'kindred' / 'memory' / 'Sol.json').read_text(encoding='utf-8'))
            self.assertEqual('mode=factions\n', (kept / 'kindred' / 'mode.properties').read_text(encoding='utf-8'))
            self.assertEqual('maxNativePlayers=8\n', (kept / 'kindred' / 'edits.properties').read_text(encoding='utf-8'))
            self.assertFalse(world.exists())

    def test_05_a_world_without_them_keeps_what_it_has(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root)
            run.finish(folder, self.Done(), 0, keep_world=True)
            kept = folder / 'world-kept'
            self.assertFalse((kept / 'level.dat').exists())
            self.assertFalse((kept / 'kindred').exists())
            self.assertTrue((kept / 'region' / 'r.0.0.mca').is_file())


class KeepFightsTest(unittest.TestCase):
    """F-27a16: the game's fight records are packed beside the console before the server's own files go."""
    WHO = 'c3eed6dc-3bd3-4239-85eb-cfc75047f22d'

    class Done:
        returncode = 0

    def seed(self, root, fights=2):
        folder = Path(root) / '101'
        (folder / 'logs').mkdir(parents=True)
        (folder / 'logs' / 'eval-result.json').write_text(json.dumps({'ticksRun': 100, 'players': {}}), encoding='utf-8')
        (folder / 'console.txt').write_text('console', encoding='utf-8')
        if fights:
            (folder / 'kindred' / 'encounters' / self.WHO).mkdir(parents=True)
        for i in range(fights):
            (folder / 'kindred' / 'encounters' / self.WHO / ('fight-%d.jsonl' % i)).write_text('{"tick":%d}\n' % i, encoding='utf-8')
        return folder

    def test_01_every_record_is_kept_and_the_servers_own_go(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root)
            self.assertEqual((True, 100), run.finish(folder, self.Done(), 0))
            with tarfile.open(folder / run.FIGHTS) as packed:
                self.assertEqual([self.WHO + '/fight-0.jsonl', self.WHO + '/fight-1.jsonl'], sorted(packed.getnames()))
                self.assertEqual(b'{"tick":1}\n', packed.extractfile(self.WHO + '/fight-1.jsonl').read())
            self.assertFalse((folder / 'kindred').exists())

    def test_02_a_run_without_a_fight_keeps_no_file(self):
        with tempfile.TemporaryDirectory() as root:
            folder = self.seed(root, fights=0)
            self.assertEqual((True, 100), run.finish(folder, self.Done(), 0))
            self.assertFalse((folder / run.FIGHTS).exists())

    def test_03_a_copy_that_fails_costs_the_run_nothing(self):
        with tempfile.TemporaryDirectory() as root:
            folder, said = self.seed(root), io.StringIO()
            with mock.patch.object(tarfile.TarFile, 'add', side_effect=OSError('no space left')), contextlib.redirect_stdout(said):
                self.assertEqual((True, 100), run.finish(folder, self.Done(), 0))
            self.assertEqual(1, said.getvalue().count('warning: the fight records of 101 were not kept: no space left'))
            self.assertFalse((folder / run.FIGHTS).exists())
            self.assertEqual('console', (folder / 'console.txt').read_text(encoding='utf-8'))
            self.assertTrue((folder / 'eval-result.json').is_file() and (folder / 'run.json').is_file())


class BridgeMeasureTest(unittest.TestCase):
    """E-71a: bridge blocks a second, per player and for the team, over every bridge run."""

    def test_01_bridge_blocks_a_second(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '101'
            folder.mkdir(parents=True)
            p = {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0, 'bridgeBlocks': 17, 'bridgeSeconds': 6.0}
            q = {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0, 'bridgeBlocks': 0, 'bridgeSeconds': 0.0}
            result = {'scenario': 'goal=nether; ticks=144000', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 144000,
                      'ticksRun': 144000, 'complete': True, 'players': {'Kindred': p, 'Sol': q}}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        seed = s['perSeed']['101']
        self.assertEqual(2.83, seed['players']['Kindred']['bridgeBlocksPerSecond'])
        self.assertNotIn('bridgeBlocksPerSecond', seed['players']['Sol'])
        self.assertEqual(2.83, seed['teamBridgeBlocksPerSecond'])
        self.assertIn('| Bridge blocks a second, the team | 2.83', score.markdown(s))

    def test_02_a_run_that_never_bridged_has_no_rate(self):
        with tempfile.TemporaryDirectory() as root:
            s = score.score(FreeSwitchTest().run_dir(root, {}), use_metrics=False)
        self.assertNotIn('teamBridgeBlocksPerSecond', s['team'])
        self.assertNotIn('Bridge blocks', score.markdown(s))


# A stand-in for run.py's main with the server replaced by a stub child: argv[1] is how the stub takes SIGTERM
# ("term": it ends; "ignore": it must be killed), argv[2] what stops run.py ("signal" or "error"), argv[3] the folder.
STOPPED_RUN = r"""
import importlib.util, os, subprocess, sys, time
from pathlib import Path
spec = importlib.util.spec_from_file_location('run', sys.argv[4])
run = importlib.util.module_from_spec(spec); spec.loader.exec_module(run)
stub, how, root = sys.argv[1], sys.argv[2], Path(sys.argv[3])
code = {'term': 'import os, time', 'ignore': 'import os, signal, time; signal.signal(signal.SIGTERM, signal.SIG_IGN)'}[stub]
code += '; open("pid", "w").write(str(os.getpid())); time.sleep(600)'
real = subprocess.Popen
run.subprocess.Popen = lambda command, **kw: real([sys.executable, '-c', code], cwd=kw['cwd'], stdout=kw['stdout'], stderr=kw['stderr'])
run.pinned = lambda: ('m', 'l', 'f')
run.launcher = lambda cache, minecraft, loader: root / 'launcher.jar'
run.fabric_api_jar = lambda fabric: None
run.vanilla_server = lambda cache, minecraft: None
run.prepare = lambda folder, *rest: folder.mkdir(parents=True, exist_ok=True)
run.STOP_WAIT = 1
if how == 'error':
    real_sleep = time.sleep
    def sleep(seconds):
        while not (root / 'out' / 'stub' / '1' / 'pid').exists():
            real_sleep(0.05)
        run.time.sleep = real_sleep  # once: the stop's own waits sleep as usual
        raise RuntimeError('a fault in the loop')
    run.time.sleep = sleep
(root / 'stub.jar').write_bytes(b'jar')
sys.argv = ['run.py', '--jar', str(root / 'stub.jar'), '--name', 'stub', '--seeds', '1', '--out', str(root / 'out')]
run.main()
"""


class StopTest(unittest.TestCase):
    """A stopped run.py leaves no server behind (a server left running keeps playing and, with a key, spending)."""

    def stopped(self, stub, how, sig=None):
        import os, signal, subprocess, time
        with tempfile.TemporaryDirectory() as root:
            script = Path(root) / 'stopped_run.py'
            script.write_text(STOPPED_RUN, encoding='utf-8')
            wrapper = subprocess.Popen([sys.executable, str(script), stub, how, root, str(HERE / 'run.py')],
                                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            pid_file = Path(root) / 'out' / 'stub' / '1' / 'pid'
            deadline = time.time() + 30
            while not (pid_file.exists() and pid_file.read_text()) and time.time() < deadline and wrapper.poll() is None:
                time.sleep(0.05)
            pid = int(pid_file.read_text())
            if sig is not None:
                wrapper.send_signal(sig)
            out, _ = wrapper.communicate(timeout=30)
            time.sleep(0.2)
            with self.assertRaises(ProcessLookupError, msg='the stub server is still running'):
                os.kill(pid, 0)
            return wrapper.returncode, out

    def test_01_sigterm_stops_the_server_and_says_so(self):
        import signal
        code, out = self.stopped('term', 'signal', signal.SIGTERM)
        self.assertEqual(128 + signal.SIGTERM, code)
        self.assertIn("seed 1: server stopped (pid", out)
        self.assertIn("on run.py's SIGTERM", out)

    def test_02_sigint_kills_a_server_that_ignores_the_stop(self):
        import signal
        code, out = self.stopped('ignore', 'signal', signal.SIGINT)
        self.assertEqual(128 + signal.SIGINT, code)
        self.assertIn("seed 1: server killed after 1 s (pid", out)
        self.assertIn("on run.py's SIGINT", out)

    def test_03_a_fault_in_the_loop_stops_the_server_too(self):
        code, out = self.stopped('term', 'error')
        self.assertNotEqual(0, code)
        self.assertIn('RuntimeError: a fault in the loop', out)
        self.assertIn("seed 1: server stopped (pid", out)
        self.assertIn("on run.py's exit", out)


class BlockedTest(unittest.TestCase):
    """E-40: blocks for reconciliation, scored apart from stuck minutes."""
    SOL, ECHO = '9e26ad61-0d9a-4812-a5fc-67ec7ccf5078', 'df828ada-60b1-415f-8a3f-86a161d71c49'

    def console(self, root, echo_comes_back):
        lines = ['[10:00:00] [Server thread/INFO]: Allocated Sol (%s). Preparing its native body.' % self.SOL,
                 '[10:00:00] [Server thread/INFO]: Allocated Echo (%s). Preparing its native body.' % self.ECHO,
                 '[10:00:00] [Server thread/INFO]: Evaluation run: /tick sprint 24000',
                 '[10:00:10] [Server thread/INFO]: Evaluation run: thinking at tick 12000: 1 slices',
                 '[10:00:15] [Server thread/ERROR]: Native player %s blocked: Native action outcome requires reconciliation' % self.SOL,
                 'java.lang.IllegalStateException: Native break outcome requires reconciliation (The block changed before an attributable break)',
                 '[10:00:15] [Server thread/INFO]: Sol picked up 1 minecraft:gravel',
                 '[10:00:16] [Server thread/ERROR]: Native player %s blocked: Native action outcome requires reconciliation' % self.ECHO,
                 'java.lang.IllegalStateException: Attack item conservation check failed; reconcile']
        if echo_comes_back:
            lines.append('[10:00:18] [Server thread/INFO]: Echo native_goto COMPLETED [Explore north for animals]')
        lines.append('[10:00:20] [Server thread/INFO]: Evaluation run: thinking at tick 24000: 1 slices')
        path = Path(root) / 'console.txt'
        path.write_text('\n'.join(lines) + '\n', encoding='utf-8')
        return path

    def test_01_a_block_lasts_to_the_next_completed_action_or_the_run_end(self):
        with tempfile.TemporaryDirectory() as root:
            found = score.blocked_of(self.console(root, True), 24000)
        self.assertEqual(18000, found['Sol'][0]['tick'])
        self.assertEqual(5.0, found['Sol'][0]['minutes'])  # to the run's end: 6,000 ticks; its own pickup does not end it
        self.assertTrue(found['Sol'][0]['reason'].startswith('Native break outcome requires reconciliation'))
        self.assertEqual(19200, found['Echo'][0]['tick'])
        self.assertEqual(2.0, found['Echo'][0]['minutes'])  # to its next completed action, 2,400 ticks on
        self.assertEqual('Attack item conservation check failed; reconcile', found['Echo'][0]['reason'])

    def test_02_scored_apart_from_stuck_minutes(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '101'
            folder.mkdir(parents=True)
            self.console(folder, False)
            players = {n: {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [{'tick': 6000, 'x': 0, 'y': 0, 'z': 0}], 'tokens': 0}
                       for n in ('Sol', 'Echo', 'Kindred')}
            result = {'scenario': 'goal=nether; ticks=24000', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 24000,
                      'ticksRun': 24000, 'complete': True, 'policy': {}, 'players': players}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        seed = s['perSeed']['101']['players']
        self.assertEqual((1, 5.0), (seed['Sol']['blockedForReconciliation'], seed['Sol']['blockedMinutes']))
        self.assertEqual((1, 4.0), (seed['Echo']['blockedForReconciliation'], seed['Echo']['blockedMinutes']))
        self.assertEqual((0, 0), (seed['Kindred']['blockedForReconciliation'], seed['Kindred']['blockedMinutes']))
        self.assertNotIn('blocks', seed['Kindred'])
        self.assertEqual([3, 3, 3], [seed[n]['stuckMinutes'] for n in ('Sol', 'Echo', 'Kindred')])  # unchanged by a block
        self.assertEqual(9.0, s['team']['blockedMinutes']['median'])
        self.assertIn('| Blocked for reconciliation, game minutes, the team (apart from stuck) | 9', score.markdown(s))

    def test_02b_latched_leg_time_is_stuck_minutes(self):
        """F-25c6k3e: the End leg's latched ticks (no second spell after a stall's one) are stuck minutes all the same."""
        self.assertEqual(3, score.stuck_minutes(1))
        self.assertEqual(9.0, score.stuck_minutes(1, 7200))
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '101'
            folder.mkdir(parents=True)
            players = {'Sol': {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [{'tick': 6000, 'x': 0, 'y': 0, 'z': 0}],
                               'tokens': 0, 'legLatchedTicks': 7200}}
            result = {'scenario': 'goal=nether; ticks=24000', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 24000,
                      'ticksRun': 24000, 'complete': True, 'policy': {}, 'players': players}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        sol = s['perSeed']['101']['players']['Sol']
        self.assertEqual((1, 9.0, 6.0), (sol['stuckSpells'], sol['stuckMinutes'], sol['legLatchedMinutes']))

    def test_03_no_console_no_blocks(self):
        self.assertEqual({}, score.blocked_of(None, 24000))



# A stand-in server for the stall watcher (M-06k4a): it logs a stop that reaches "Saving worlds" and, with argv[1]
# "hang", never saves; with "save", it saves and exits. The watcher's bounds are cut to seconds.
STALLED_RUN = r"""
import importlib.util, subprocess, sys, time
from pathlib import Path
spec = importlib.util.spec_from_file_location('run', sys.argv[3])
run = importlib.util.module_from_spec(spec); spec.loader.exec_module(run)
how, root = sys.argv[1], Path(sys.argv[2])
code = 'import sys, time; print("Stopping server"); print("Saving worlds", flush=True); '
code += {'hang': 'time.sleep(600)', 'save': 'time.sleep(1); print("ThreadedAnvilChunkStorage: All dimensions are saved", flush=True)'}[how]
real = subprocess.Popen
# The server's start only (it alone runs in the seed's folder); the dump's own jstack runs as it is.
run.subprocess.Popen = lambda command, **kw: (real([sys.executable, '-c', code], cwd=kw['cwd'], stdout=kw['stdout'], stderr=kw['stderr'])
                                              if 'cwd' in kw else real(command, **kw))
run.pinned = lambda: ('m', 'l', 'f')
run.launcher = lambda cache, minecraft, loader: root / 'launcher.jar'
run.fabric_api_jar = lambda fabric: None
run.vanilla_server = lambda cache, minecraft: None
def prepare(folder, *rest):
    (folder / 'world' / 'region').mkdir(parents=True, exist_ok=True)
    (folder / 'world' / 'level.dat').write_bytes(b'l')
    (folder / 'world' / 'region' / 'r.0.0.mca').write_bytes(b'r')
run.prepare = prepare
run.STALL, run.STALL_KILL = 2, 8
real_dump = run.dump_stall
run.dump_stall = lambda folder, process: real_dump(folder, process, dumps=2, apart=0)
(root / 'stub.jar').write_bytes(b'jar')
sys.argv = ['run.py', '--jar', str(root / 'stub.jar'), '--name', 'stub', '--seeds', '1', '--out', str(root / 'out')]
run.main()
"""


class StallTest(unittest.TestCase):
    """A stop that hangs at "Saving worlds" is dumped, then killed, before --timeout (M-06k4a)."""

    def test_01_the_decision_from_the_console(self):
        self.assertEqual(('none', None), run.stall_action('Starting\n', None, 100))
        self.assertEqual(('watch', 100), run.stall_action('Stopping server\nSaving worlds\n', None, 100))
        self.assertEqual(('watch', 100), run.stall_action('Saving worlds\n', 100, 100 + run.STALL - 1))
        self.assertEqual(('dump', 100), run.stall_action('Saving worlds\n', 100, 100 + run.STALL))
        self.assertEqual(('kill', 100), run.stall_action('Saving worlds\n', 100, 100 + run.STALL_KILL))
        self.assertEqual(('none', None), run.stall_action('Saving worlds\nAll dimensions are saved\n', 100, 100 + run.STALL_KILL))

    def stalled(self, how):
        import subprocess
        with tempfile.TemporaryDirectory() as root:
            script = Path(root) / 'stalled_run.py'
            script.write_text(STALLED_RUN, encoding='utf-8')
            done = subprocess.run([sys.executable, str(script), how, root, str(HERE / 'run.py')], capture_output=True, text=True, timeout=90)
            stall = Path(root) / 'out' / 'stub' / '1' / 'stall'
            files = sorted(p.name for p in stall.iterdir()) if stall.is_dir() else []
            world = (stall / 'world-files.txt').read_text(encoding='utf-8') if (stall / 'world-files.txt').is_file() else ''
            info = json.loads((stall.parent / 'run.json').read_text(encoding='utf-8'))
            return done.stdout + done.stderr, files, world, info

    def test_02_a_hung_stop_is_dumped_then_killed(self):
        out, files, world, info = self.stalled('hang')
        self.assertIn('seed 1: its stop has stood at "Saving worlds"', out)
        self.assertIn('seed 1: its stop hung', out)
        self.assertIn('seed 1 ended: exit -9', out)
        self.assertEqual(['threads-1.txt', 'threads-2.txt', 'world-files.txt'], files)
        self.assertIn('level.dat', world)
        self.assertIn('region/r.0.0.mca', world)
        self.assertEqual('stall/', info['stopHung']['dumps'])  # counted in its own record, not silent
        self.assertGreaterEqual(info['stopHung']['killedAfter'], 8)

    def test_03_a_stop_that_saves_is_left_alone(self):
        out, files, world, info = self.stalled('save')
        self.assertNotIn('its stop', out)
        self.assertIn('seed 1 ended: exit 0', out)
        self.assertEqual([], files)
        self.assertNotIn('stopHung', info)

    def test_04_the_summary_says_so(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '109'
            folder.mkdir(parents=True)
            players = {n: {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0} for n in ('Sol', 'Echo', 'Kindred')}
            result = {'scenario': 'goal=none; mode=factions; ticks=144000', 'kind': 'earned', 'build': 'x', 'seed': 109, 'ticks': 144000,
                      'ticksRun': 144001, 'complete': True, 'policy': {}, 'players': players}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            (folder / 'run.json').write_text(json.dumps({'exit': -9, 'stopHung': {'killedAfter': 600, 'dumps': 'stall/'}}), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        self.assertEqual({'109': {'killedAfter': 600, 'dumps': 'stall/'}}, s['stopHung'])
        self.assertIn('Seed 109: stop hung past Saving worlds, killed at 600 s, dumps in stall/ (M-06k4a).', score.markdown(s))



STAGE_RUN = r"""
import importlib.util, subprocess, sys
from pathlib import Path
spec = importlib.util.spec_from_file_location('run', sys.argv[3])
run = importlib.util.module_from_spec(spec); spec.loader.exec_module(run)
how, root = sys.argv[1], Path(sys.argv[2])
# A server that plays, prints its lines, and saves (or hangs) when it is told to stop. As the real one does, it says so
# only when told on its console: SIGTERM ends its log first, so a world it saved then cannot be known to be whole.
code = '''
import os, signal, sys, threading, time
how = sys.argv[1]
def stop():
    if sys.stdin.readline() != "stop\\n" or how == "deaf":
        return
    print("Saving worlds", flush=True)
    if how == "hang":
        time.sleep(600)
    open("world/saved-at-stop", "w").write("yes")
    print("All dimensions are saved", flush=True)
    os._exit(0)
signal.signal(signal.SIGTERM, lambda *_: os._exit(143))
threading.Thread(target=stop, daemon=True).start()
print("[10:00:00] [Server thread/INFO]: Sol goal at 1 2 3: looking", flush=True)
time.sleep(2)
if how != "never":
    print("[10:00:02] [Server thread/INFO]: Sol stands in the fortress", flush=True)
    time.sleep(60)
print("Saving worlds"); print("All dimensions are saved", flush=True)
'''
real = subprocess.Popen
run.subprocess.Popen = lambda command, **kw: (real([sys.executable, '-c', code, how], cwd=kw['cwd'], stdin=kw['stdin'], stdout=kw['stdout'], stderr=kw['stderr'])
                                              if 'cwd' in kw else real(command, **kw))
run.pinned = lambda: ('m', 'l', 'f')
run.launcher = lambda cache, minecraft, loader: root / 'launcher.jar'
run.fabric_api_jar = lambda fabric: None
run.vanilla_server = lambda cache, minecraft: None
def prepare(folder, seed, *rest):
    folder.mkdir(parents=True)
    (folder / 'level-seed').write_text(seed)
    if '--from-stage' not in sys.argv:
        (folder / 'world' / 'entities').mkdir(parents=True)
        (folder / 'world' / 'entities' / 'r.0.0.mca').write_bytes(b'mobs')
        (folder / 'world' / 'session.lock').write_bytes(b'')
run.prepare = prepare
run.STALL, run.STALL_KILL, run.STOP_WAIT = 2, 5, 3
run.dump_stall = lambda folder, process: None
if not (root / 'stub.jar').exists():
    (root / 'stub.jar').write_bytes(b'jar')
sys.argv = ['run.py', '--jar', str(root / 'stub.jar'), '--out', str(root / 'out')] + sys.argv[4:]
run.main()
"""


class StageBatchTest(unittest.TestCase):
    """E-40s: a run stopped on a line keeps its whole world; runs start from copies of it; none of them qualifies."""

    def go(self, root, how, *args):
        import subprocess
        script = Path(root) / 'stage_run.py'
        script.write_text(STAGE_RUN, encoding='utf-8')
        done = subprocess.run([sys.executable, str(script), how, str(root), str(HERE / 'run.py'), *args], capture_output=True, text=True, timeout=90)
        return done.returncode, done.stdout + done.stderr

    def make(self, root, how='save'):
        return self.go(root, how, '--name', 'made', '--seeds', '101', '--stop-on', 'stands in the fortress')

    def test_01_a_line_is_seen_once_whole_and_never_missed_between_looks(self):
        with tempfile.TemporaryDirectory() as root:
            path = Path(root) / 'console.txt'
            watch = run.LineWatch(path, 'in the fortress')
            self.assertIsNone(watch.look(), 'no file yet')
            path.write_text('one\nSol stands in the for', encoding='utf-8')
            self.assertIsNone(watch.look(), 'half a line')
            with open(path, 'a', encoding='utf-8') as f:
                f.write('tress\n' + 'later\n' * 50000)
            self.assertEqual('Sol stands in the fortress', watch.look())
            self.assertIsNone(watch.look(), 'each byte read once')

    def test_01a_a_console_command_is_sent_once_when_its_line_first_comes(self):
        import io
        with tempfile.TemporaryDirectory() as root:
            path = Path(root) / 'console.txt'
            send = run.ConsoleSend(path, 'Done \\(=>spark profiler start')
            process = SimpleNamespace(stdin=io.BytesIO())
            path.write_text('Starting\n', encoding='utf-8')
            send.look(process)
            self.assertEqual(b'', process.stdin.getvalue(), 'nothing before its line')
            with open(path, 'a', encoding='utf-8') as f:
                f.write('Done (3.2s)! For help\nDone (again)\n')
            send.look(process)
            send.look(process)
            self.assertEqual(b'spark profiler start\n', process.stdin.getvalue(), 'once, whatever comes after')
        with self.assertRaises(SystemExit):
            run.ConsoleSend(Path('x'), 'no command')

    def test_02_what_counts_as_saved(self):
        self.assertTrue(run.saved_cleanly('Saving worlds\nAll dimensions are saved\n', False, 0))
        self.assertFalse(run.saved_cleanly('Saving worlds\nAll dimensions are saved\n', False, 143), 'ended by a signal')
        self.assertFalse(run.saved_cleanly('Saving worlds\nAll dimensions are saved\n', True, 0), 'a hung stop, saved in the end')
        self.assertFalse(run.saved_cleanly('Saving worlds\nAll dimensions are saved\n', False, -9), 'killed')
        self.assertFalse(run.saved_cleanly('Saving worlds\n', False, 0))
        self.assertFalse(run.saved_cleanly('All dimensions are saved\nSaving worlds\n', False, 0), 'saved before, not at the stop')

    def test_03_stopped_on_its_line_the_whole_world_is_kept_and_started_from(self):
        with tempfile.TemporaryDirectory() as root:
            code, out = self.make(root)
            self.assertEqual(0, code, out)
            seed = Path(root) / 'out' / 'made-stage' / '101'
            self.assertIn('stopped 0 s after its line', out)
            self.assertFalse((seed / 'world').exists())
            kept = seed / 'stage-world'
            self.assertEqual(b'mobs', (kept / 'world' / 'entities' / 'r.0.0.mca').read_bytes(), 'the whole world, its mobs with it')
            self.assertTrue((kept / 'world' / 'saved-at-stop').is_file(), 'as its stop saved it')
            info = json.loads((kept / 'stage.json').read_text(encoding='utf-8'))
            self.assertEqual('101', info['seed'])
            self.assertIn('Sol stands in the fortress', info['line'])
            self.assertEqual('kept', json.loads((seed / 'run.json').read_text(encoding='utf-8'))['stage']['outcome'])
            code, out = self.go(root, 'never', '--name', 'tried', '--from-stage', str(seed), '--repeat', '2')
            self.assertEqual(0, code, out)
            tried = Path(root) / 'out' / 'tried-stage'
            self.assertEqual(['101-r1', '101-r2'], sorted(p.name for p in tried.iterdir() if p.is_dir()))
            self.assertEqual('101', (tried / '101-r2' / 'level-seed').read_text())
            batch = json.loads((tried / 'build.json').read_text(encoding='utf-8'))['stageBatch']
            self.assertEqual('stage batch, non-qualifying', batch['label'])
            self.assertEqual(['101-r1', '101-r2'], batch['worlds']['101']['runs'])
            self.assertEqual(info['sha256'], run.digest(kept / 'world'), 'the kept world is not touched by its runs')

    def test_03a_memory_arms_differ_in_the_named_files_alone(self):
        with tempfile.TemporaryDirectory() as root:
            code, out = self.make(root)
            self.assertEqual(0, code, out)
            seed = Path(root) / 'out' / 'made-stage' / '101'
            world = seed / 'stage-world' / 'world'
            memory = world / 'kindred' / 'memory'
            memory.mkdir(parents=True)
            sol = '00000000-0000-4000-8000-000000000001'
            (memory / (sol + '.atlas.json')).write_bytes(b'{ "chunks": [1] }')
            (memory / (sol + '.json')).write_text('{"portal": 1}')
            info = json.loads((seed / 'stage-world' / 'stage.json').read_text())
            info['sha256'] = run.digest(world)
            (seed / 'stage-world' / 'stage.json').write_text(json.dumps(info))
            arms = ('--memory-arm', 'kept=own:atlas', '--memory-arm', 'cleared=empty:atlas')
            code, out = self.go(root, 'never', '--name', 'arms', '--from-stage', str(seed), *arms)
            self.assertEqual(0, code, out)
            tried = Path(root) / 'out' / 'arms-stage'
            self.assertEqual(['101-cleared-r1', '101-kept-r1'], sorted(p.name for p in tried.iterdir() if p.is_dir()))
            started = run.digest(world, {'kindred/memory/' + sol + '.atlas.json'})
            self.assertNotEqual(info['sha256'], started)
            for arm in ('kept', 'cleared'):
                self.assertEqual({'arm': arm, 'startedWithSha256': started, 'recalled': 0},
                                 json.loads((tried / ('101-%s-r1' % arm) / 'run.json').read_text())['memory'])
            copy = Path(root) / 'copy'
            shutil.copytree(world, copy / 'world')
            (copy / 'world' / 'entities' / 'r.0.0.mca').write_bytes(b'moved')
            with self.assertRaisesRegex(SystemExit, 'not the kept one'):
                run.start_memory(copy, seed / 'stage-world', {'memory/' + sol + '.atlas.json': b'{}'})
            batch = json.loads((tried / 'build.json').read_text())['stageBatch']
            self.assertEqual('stage batch, non-qualifying', batch['label'])
            told = batch['worlds']['101']['memoryArms']
            self.assertEqual(['memory/*.atlas.json'], [name for name, _ in told['kept']['files']])
            self.assertNotEqual(told['kept']['files'], told['cleared']['files'])
            self.assertNotIn(sol, json.dumps(batch))
            self.assertEqual(info['sha256'], run.digest(world), 'the kept world is not touched')
            code, out = self.go(root, 'never', '--name', 'no', '--seeds', '5', *arms)
            self.assertNotEqual(0, code)
            self.assertIn('only with --from-stage', out)

    def test_04_a_hung_stop_or_a_line_never_reached_keeps_no_world(self):
        for how, said, outcome in (('hang', 'its world thrown away', 'stop hung or not saved'),
                                   ('deaf', 'did not take its stop', 'stop hung or not saved'), ('never', 'never reached its line', 'not reached')):
            with tempfile.TemporaryDirectory() as root:
                code, out = self.make(root, how)
                self.assertIn(said, out)
                self.assertFalse((Path(root) / 'out' / 'made-stage' / '101' / 'stage-world').exists(), how)
                info = json.loads((Path(root) / 'out' / 'made-stage' / '101' / 'run.json').read_text(encoding='utf-8'))
                self.assertEqual(outcome, info['stage']['outcome'], 'told apart in the seed\'s own record')

    def test_07_a_wait_between_the_line_and_the_stop(self):
        with tempfile.TemporaryDirectory() as root:
            code, out = self.go(root, 'save', '--name', 'made', '--seeds', '101', '--stop-on', 'stands in the fortress', '--stop-wait', '3')
            self.assertEqual(0, code, out)
            self.assertRegex(out, r'stopped [345] s after its line')
            self.assertTrue((Path(root) / 'out' / 'made-stage' / '101' / 'stage-world' / 'stage.json').is_file())

    def test_05_another_build_or_an_edited_world_is_refused(self):
        with tempfile.TemporaryDirectory() as root:
            self.make(root)
            seed = Path(root) / 'out' / 'made-stage' / '101'
            again = ('--name', 'x', '--from-stage', str(seed))
            level = seed / 'stage-world' / 'world' / 'entities' / 'r.0.0.mca'
            level.write_bytes(b'edited')
            code, out = self.go(root, 'never', *again)
            self.assertNotEqual(0, code)
            self.assertIn('not as it was kept', out)
            level.write_bytes(b'mobs')
            (Path(root) / 'stub.jar').write_bytes(b'another build')
            code, out = self.go(root, 'never', *again)
            self.assertNotEqual(0, code)
            self.assertIn('made by another build', out)
            code, out = self.go(root, 'never', *again, '--other-build')
            self.assertEqual(0, code, 'meant, and said: ' + out)
            world = json.loads((Path(root) / 'out' / 'x-stage' / 'build.json').read_text(encoding='utf-8'))['stageBatch']['worlds']['101']
            self.assertFalse(world['sameBuild'])
            self.assertEqual(json.loads((seed / 'stage-world' / 'stage.json').read_text(encoding='utf-8'))['jarSha256'], world['madeBy'])
            level.write_bytes(b'edited')
            code, out = self.go(root, 'never', *again, '--other-build')
            self.assertIn('not as it was kept', out, 'an edited world is refused whatever is meant')
            code, out = self.go(root, 'never', *again, '--policy', 'bases=false')
            self.assertNotEqual(0, code)

    def test_06_the_summary_says_non_qualifying_and_counts_by_world_and_no_comparison_takes_it(self):
        with tempfile.TemporaryDirectory() as root:
            build = Path(root) / 'tried-stage'
            for name, stages in (('101-r1', {'nether_entered': 1}), ('101-r2', {'nether_entered': 1, 'blaze_rods': 900})):
                (build / name).mkdir(parents=True)
                players = {'Sol': {'stages': stages, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0}}
                result = {'scenario': 'goal=dragon; ticks=72000', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 72000,
                          'ticksRun': 72000, 'complete': True, 'policy': {}, 'players': players}
                result['items'] = {'untaggedPickups': 0 if name == '101-r1' else 1, 'violationCount': 1 if name == '101-r1' else 2, 'violations': [
                    'tick 61: Sol started with {minecraft:dirt=9}', 'tick 90: Sol gained 1 minecraft:diamond from nothing'][:1 if name == '101-r1' else 2]}
                (build / name / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            batch = {'label': run.STAGE_LABEL, 'stopOn': None, 'restartLoses': run.RESTART_LOSES, 'worlds': {
                '101': {'line': '[1] [x]: Sol stands in the fortress', 'sha256': 'a', 'runs': ['101-r1', '101-r2'], 'madeBy': '0123456789abcdef', 'sameBuild': False}}}
            (build / 'build.json').write_text(json.dumps({'jar': 'x.jar', 'stageBatch': batch}), encoding='utf-8')
            s = score.score(build, use_metrics=False)
            text = score.markdown(s)
            self.assertEqual(['stage batch, non-qualifying'], s['kinds'])
            self.assertIn('STAGE BATCH, NON-QUALIFYING', text)
            self.assertNotIn(', EARNED', text)
            self.assertIn('| 101 | **another build** (jar 0123456789ab) | Sol stands in the fortress | 2 of 2 | 0, 0 | 1 of 2 | nether_entered, blaze_rods | 1 + 0; 0, 1 + 1; 1 |', text)
            self.assertIn("each player's goal", text)
            path = build / 'summary.json'
            path.write_text(json.dumps(s), encoding='utf-8')
            argv = sys.argv
            sys.argv = ['compare.py', str(path), str(path)]
            try:
                with self.assertRaises(SystemExit) as refused:
                    compare.main()
            finally:
                sys.argv = argv
            self.assertIn('non-qualifying', str(refused.exception))


class ActivityCapTest(unittest.TestCase):
    """E-40c12a: the daily activity cap each run played under, one line in the summary."""

    def test_01_set_by_the_scenario_with_the_store_read_back(self):
        result = {'activityCapHours': 24, 'activityCap': 'set by the scenario', 'activityCapsStoredHours': {'Sol': 24.0, 'Echo': 24.0}}
        self.assertEqual("24 h, set by the scenario (the eval's operator policy), stored Echo 24 h, Sol 24 h", score.activity_cap(result))

    def test_02_not_set_is_the_default(self):
        self.assertEqual('default 2 h, not set, not read back', score.activity_cap({'activityCapHours': None, 'activityCap': 'default 2 h, not set'}))

    def test_03_an_older_record_says_it_did_not_record_one(self):
        self.assertTrue(score.activity_cap({}).startswith('not recorded'))

    def test_04_the_summary_prints_it(self):
        with tempfile.TemporaryDirectory() as root:
            folder = Path(root) / 'b' / '101'
            folder.mkdir(parents=True)
            players = {n: {'stages': {}, 'deaths': [], 'deathsNotListed': 0, 'stuck': [], 'tokens': 0} for n in ('Sol', 'Echo', 'Kindred')}
            result = {'scenario': 'goal=dragon; ticks=288000; cap=24', 'kind': 'earned', 'build': 'x', 'seed': 101, 'ticks': 288000,
                      'ticksRun': 288000, 'complete': True, 'policy': {}, 'players': players, 'activityCapHours': 24,
                      'activityCap': "set by the scenario (the eval's operator policy)",
                      'activityCapsStoredHours': {'Echo': 24.0, 'Kindred': 24.0, 'Sol': 24.0}}
            (folder / 'eval-result.json').write_text(json.dumps(result), encoding='utf-8')
            s = score.score(folder.parent, use_metrics=False)
        self.assertIn("Daily activity cap: 24 h, set by the scenario (the eval's operator policy), stored Echo 24 h, Kindred 24 h, Sol 24 h.",
                      score.markdown(s))


class ProbeTest(unittest.TestCase):
    """E-40p: the Actions probe's inputs refused before a runner is taken, and a seed cut short never scored."""
    LINE = ("starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; "
            "lessons=on; atlas=on; rescue=on; advice=on")

    @classmethod
    def setUpClass(cls):
        spec = importlib.util.spec_from_file_location('eval_probe', Path(__file__).with_name('probe.py'))
        cls.probe = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.probe)

    def test_01_a_line_is_passed_on_to_the_letter_and_only_its_ticks_replaced(self):
        self.assertEqual(self.probe.plan('101, 202', self.LINE), {'seeds': ['101', '202'], 'scenario': self.LINE, 'ticks': 288000})
        shorter = self.probe.plan('-5', self.LINE, '12000')
        self.assertEqual(shorter['scenario'], self.LINE.replace('288000', '12000'))
        self.assertEqual((shorter['seeds'], shorter['ticks']), (['-5'], 12000))

    def test_02_an_input_it_may_not_have_is_refused(self):
        many = ','.join(str(n) for n in range(self.probe.MOST_SEEDS + 1))
        for seeds in ('', ' , ', 'abc', '1;rm', '1,1', '../2', many):
            with self.assertRaises(ValueError, msg=seeds):
                self.probe.plan(seeds, self.LINE)
        for line in ('', 'goal=dragon', 'ticks=1; ticks=2', self.LINE.replace('strategist=off', 'strategist=on'),
                     self.LINE.replace('voice=off', 'voice = ON'), self.LINE + '\nsha=evil'):
            with self.assertRaises(ValueError, msg=line):
                self.probe.plan('101', line)
        for ticks in ('0', '-1', 'x', '1e5'):
            with self.assertRaises(ValueError, msg=ticks):
                self.probe.plan('101', self.LINE, ticks)

    def test_03_a_seed_that_did_not_run_its_whole_scenario_is_wrong(self):
        with tempfile.TemporaryDirectory() as folder:
            run = Path(folder) / 'run.json'
            self.assertIn('no run.json', self.probe.check(folder, 100))
            run.write_text(json.dumps({'exit': 143, 'result': False, 'ticksRun': None}))
            self.assertIn('no eval-result.json', self.probe.check(folder, 100))
            run.write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': 99}))
            self.assertIn('99 of 100', self.probe.check(folder, 100))
            run.write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': 100}))
            self.assertIsNone(self.probe.check(folder, 100))

    def test_04_each_seeds_record_and_the_summary_say_the_host(self):
        with tempfile.TemporaryDirectory() as folder:
            build, jar = Path(folder) / 'b', Path(folder) / 'x.jar'
            jar.write_bytes(b'one')
            for seed, seconds in (('101', 1910), ('202', 2000)):
                (build / seed).mkdir(parents=True)
                (build / seed / 'run.json').write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': 288000, 'seconds': seconds}))
                self.probe.host(build / seed, jar)
            info = json.loads((build / '101' / 'run.json').read_text())
            self.assertEqual((info['ticksASecond'], info['ticksRun'], len(info['jarSha256'])), (150.8, 288000, 64))
            self.assertGreater(info['host']['cores'], 0)
            (build / '101' / 'run.json').write_text(json.dumps({'exit': -9, 'result': True, 'ticksRun': 24000, 'seconds': 837,
                                                               'stopHung': {'killedAfter': 601, 'dumps': 'stall/'}}))
            self.assertEqual(self.probe.host(build / '101', jar)['ticksASecond'], 101.7)
            (build / '101' / 'run.json').write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': 288000, 'seconds': 1910}))
            self.probe.host(build / '101', jar)
            (build / 'summary.md').write_text('# Evaluation summary: b\n\nRuns: 2 seeds')
            self.probe.note(build)
            text = (build / 'summary.md').read_text()
            self.assertTrue(text.startswith('# Evaluation summary: b\n\n## Host'), text[:80])
            for said in ('Runs: 2 seeds', 'could not run out here', 'took 33 minutes', 'the same jar'):
                self.assertIn(said, text)
            jar.write_bytes(b'two')
            self.probe.host(build / '202', jar)
            slow = json.loads((build / '101' / 'run.json').read_text()); slow['seconds'] = 7300
            (build / '101' / 'run.json').write_text(json.dumps(slow))
            text = self.probe.note(build)
            self.assertIn('jars differ', text)
            self.assertIn('allowance could run out', text)

    def staged(self, **given):
        return self.probe.stage(self.probe.plan('101,202', self.LINE), **given)

    def test_05_a_stage_batchs_inputs_go_together_or_are_refused(self):
        plain = self.staged()
        self.assertEqual((plain['staged'], plain['runs']), (False, {'101': ['101'], '202': ['202']}))
        kept = self.staged(stop_on=r'\]: \w+ sees a fortress at ', stop_wait='5')
        self.assertEqual((kept['staged'], kept['stopOn'], kept['runs']['101']), (True, r'\]: \w+ sees a fortress at ', ['101']))
        again = self.staged(stage_run='77', jar_run='77', repeat='3')
        self.assertEqual(again['runs'], {'101': ['101-r1', '101-r2', '101-r3'], '202': ['202-r1', '202-r2', '202-r3']})
        self.assertEqual(self.staged(stage_run='77', jar_run='77')['runs']['202'], ['202-r1'])
        # Another jar than the worlds' own only when said: ref's own build, or another batch's.
        self.assertEqual([self.staged(stage_run='77', jar_run=jar, other_build=True)['otherBuild'] for jar in ('', '78')], [True, True])
        self.assertFalse(again['otherBuild'])
        arms = self.staged(stage_run='77', jar_run='77', repeat='2', arms='kept=own:atlas,cleared=empty:atlas')
        self.assertEqual(arms['runs']['101'], ['101-kept-r1', '101-cleared-r1', '101-cleared-r2', '101-kept-r2'])
        with self.assertRaisesRegex(ValueError, 'held out'):
            self.probe.stage(self.probe.plan('93594945', self.LINE), stage_run='77', jar_run='77', arms='kept=own:atlas')
        for wrong in ({'arms': 'kept=own:atlas'}, {'stage_run': '77', 'jar_run': '77', 'arms': 'kept=/etc'}, {'stop_on': '('}, {'stop_on': 'a\nb'}, {'stop_wait': '5'}, {'stop_on': 'x', 'stop_wait': 'soon'}, {'repeat': '2'},
                      {'stage_run': '77'}, {'stage_run': '77', 'jar_run': '78'}, {'stage_run': 'x', 'jar_run': 'x'},
                      {'stage_run': '77', 'jar_run': '77', 'repeat': '0'}, {'other_build': True},
                      {'stage_run': '77', 'jar_run': '77', 'other_build': True}):
            with self.assertRaises(ValueError, msg=wrong):
                self.staged(**wrong)

    def test_06_a_seed_stopped_at_its_line_is_right_only_with_its_world_kept(self):
        with tempfile.TemporaryDirectory() as folder:
            run = Path(folder) / 'run.json'
            def ended(outcome, ticks=40, result=True):
                run.write_text(json.dumps({'exit': 0, 'result': result, 'ticksRun': ticks, 'stage': {'outcome': outcome}}))
            ended('kept')
            self.assertIn('40 of 100', self.probe.check(folder, 100))
            self.assertIn('not there', self.probe.check(folder, 100, True))
            (Path(folder) / self.probe.KEPT_APART).write_text('apart')
            self.assertIsNone(self.probe.check(folder, 100, True))
            ended('not reached', 100)
            self.assertIsNone(self.probe.check(folder, 100, True))
            ended('not reached', 99)
            self.assertIn('99 of 100', self.probe.check(folder, 100, True))
            for outcome in ('stop hung or not saved', 'ended before its stop'):
                ended(outcome, 100)
                self.assertIn(outcome, self.probe.check(folder, 100, True))
            run.write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': 100}))
            self.assertIn('no stage outcome', self.probe.check(folder, 100, True))

    def test_07_the_jobs_artifacts_become_one_build_each_run_from_its_latest_right_attempt(self):
        with tempfile.TemporaryDirectory() as folder:
            got, build = Path(folder) / 'got', Path(folder) / 'build'
            planned = self.staged(stage_run='77', jar_run='77', repeat='2')
            def job(seed, attempt, **ticks):
                for run, n in ticks.items():
                    at = got / ('e40-seed-%s-%d' % (seed, attempt)) / ('%s-%s' % (seed, run))
                    at.mkdir(parents=True)
                    (at / 'run.json').write_text(json.dumps({'exit': 0, 'result': True, 'ticksRun': n, 'attempt': attempt}))
                (at.parent / 'build.json').write_text(json.dumps({'jar': 'k.jar', 'stageBatch': {'worlds': {seed: {'runs': []}}}}))
            job('101', 2, r1=288000, r2=288000)
            job('101', 10, r1=288000, r2=5)
            job('202', 1, r1=7)
            missing = self.probe.gather(got, build, planned)
            self.assertEqual(len(missing), 2, missing)
            self.assertIn('202-r1 (ran 7 of 288000', missing[0])
            self.assertIn('202-r2 (no run.json', missing[1])
            self.assertEqual([json.loads((build / r / 'run.json').read_text())['attempt'] for r in ('101-r1', '101-r2')], [10, 2])
            self.assertEqual(list(json.loads((build / 'build.json').read_text())['stageBatch']['worlds']), ['101'])


if __name__ == '__main__':
    unittest.main()
