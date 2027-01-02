"""The recordings' reader without Java: the golden shard the Java tests write, and each thing it must refuse."""
import contextlib, gzip, hashlib, importlib.util, io, json, tempfile, unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("eval_experience", Path(__file__).with_name("experience.py"))
experience = importlib.util.module_from_spec(spec)
spec.loader.exec_module(experience)

GOLDEN = Path(__file__).parents[2] / "companion-core/src/test/resources/experience/golden-00000.jsonl"


def closed(lines):
    """The lines with the footer's hash made right again, so that only a change itself can be what is caught."""
    footer = json.loads(lines[-1])
    footer["sha256"] = hashlib.sha256("".join(line + "\n" for line in lines[:-1]).encode()).hexdigest()
    return [*lines[:-1], json.dumps(footer, separators=(",", ":"))]


class ExperienceTest(unittest.TestCase):
    def setUp(self):
        kept = tempfile.TemporaryDirectory()
        self.addCleanup(kept.cleanup)
        self.folder = Path(kept.name) / "918273" / "experience"
        self.folder.mkdir(parents=True)
        self.golden = GOLDEN.read_text(encoding="utf-8").splitlines()

    def write(self, lines, name="golden-00000.jsonl"):
        path = self.folder / name
        path.write_bytes("".join(line + "\n" for line in lines).encode())
        return path

    def split(self):
        """The golden episode in two shards, the second holding its last event."""
        footer = json.loads(self.golden[-1])
        first = {**footer, "end": "rotated", "events": 3, "losses": None, "missing": ["losses"],
                 "actors": {"a1": {"first": 1, "last": 2, "events": 2, "dropped": 0}, "a2": footer["actors"]["a2"]}}
        second = {**footer, "shard": 1, "events": 1, "actors": {"a1": {"first": 3, "last": 3, "events": 1, "dropped": 0}}}
        return (closed([*self.golden[:4], json.dumps(first)]),
                closed([self.golden[0].replace('"shard":0', '"shard":1'), self.golden[4], json.dumps(second)]))

    def test_the_golden_shard_java_writes_is_sound(self):
        self.write(self.golden)
        result = experience.summary([self.folder.parent])
        self.assertEqual([], result["problems"])
        row, = result["episodes"]
        self.assertEqual((4, 0, 2, True, "fixture", True, False),
                         tuple(row[k] for k in ("events", "dropped", "actors", "valid", "provenance", "staged", "truncated")))
        self.assertEqual({"combat": 2, "recovery": 1}, row["skills"])

    def test_a_compressed_shard_reads_the_same(self):
        (self.folder / "golden-00000.jsonl.gz").write_bytes(gzip.compress(GOLDEN.read_bytes()))
        self.assertEqual([], experience.summary([self.folder])["problems"])

    def test_what_the_contract_refuses_is_refused(self):
        for why, line, old, new in (
                ("another schema", 0, "kindred.experience.v1", "kindred.experience.v2"),
                ("no provenance", 0, '"provenance":"fixture",', ""),
                ("a fixture passed off as earned", 0, '"staged":true', '"staged":false'),
                ("a field nobody knows", 1, '"tick":100', '"tick":100,"thought":"hungry"'),
                ("a null not named missing", 1, '"missing":["executed",', '"missing":['),
                ("something known named missing", 1, '"missing":[', '"missing":["goal",'),
                ("a name for an actor", 1, '"actorId":"a1"', '"actorId":"Sol"'),
                ("a UUID in a fact", 1, "minecraft:stone_sword", "0f14d0ab_9605_4a62_a9e4_5ed26688389b"),
                ("a gap not owned to", 3, '"sequence":2,', '"sequence":3,'),
                ("a number used twice", 3, '"sequence":2,', '"sequence":1,'),
                ("time running backwards", 3, '"tick":130', '"tick":99'),
                ("the outcome of something later", 3, '"outcomeOf":1', '"outcomeOf":2'),
                ("another event's observation", 3, '"nextObservation":2', '"nextObservation":3'),
                ("free text", 3, "lost_sight", "Lost sight of Steve"),
                ("the world's secrets in what it saw", 1, '"armour":null', '"world_seed":1'),
                ("an unknown kind", 2, "checkpoint", "thought"),
                ("a repeated key", 1, '"tick":100', '"tick":100,"tick":100'),
                ("true for a number", 1, '"tick":100', '"tick":true'),
                ("true for a number in the footer", 5, '"a2":{"first":1', '"a2":{"first":true'),
                ("a number past what Java holds", 1, '"score":60.250', '"score":9223372036854775808'),
                ("a list for a word", 2, '"kind":"checkpoint"', '"kind":["checkpoint"]'),
                ("a footer that counts wrongly", 5, '"events":4', '"events":5'),
                ("a loss unexplained", 5, '"queueFull":0', '"queueFull":-1')):
            with self.subTest(why):
                self.assertIn(old, self.golden[line])
                lines = list(self.golden)
                lines[line] = lines[line].replace(old, new)
                problems = experience.Shard(self.write(closed(lines))).problems
                self.assertTrue(problems)
                self.assertNotIn("hashed", problems[0])

    def test_a_shard_changed_or_cut_after_it_was_closed_is_found_out(self):
        changed = [self.golden[0], self.golden[1].replace("11.500", "12.500"), *self.golden[2:]]
        self.assertIn("hashed", experience.Shard(self.write(changed)).problems[0])
        self.assertTrue(experience.Shard(self.write(self.golden[:-1])).problems)
        self.assertTrue(experience.Shard(self.write([*self.golden, self.golden[1]])).problems)
        for cut in range(0, GOLDEN.stat().st_size, 97):
            path = self.folder / "cut.jsonl"
            path.write_bytes(GOLDEN.read_bytes()[:cut])
            self.assertTrue(experience.Shard(path).problems, cut)

    def test_an_episode_is_whole_or_it_is_said(self):
        first, second = self.split()
        self.write(first)
        self.assertIn("its last shard is not there", [p["problem"] for p in experience.summary([self.folder])["problems"]])
        self.write(second, "golden-00001.jsonl")
        result = experience.summary([self.folder])
        self.assertEqual([], result["problems"])
        self.assertEqual((2, 4), (result["episodes"][0]["shards"], result["episodes"][0]["events"]))
        (self.folder / "golden-00000.jsonl").unlink()
        self.assertTrue(experience.summary([self.folder])["problems"])

    def test_the_command_fails_on_nothing_and_names_what_a_crash_left(self):
        said = io.StringIO()
        with contextlib.redirect_stdout(said):
            self.assertEqual(1, experience.main([str(self.folder)]))
            self.write(self.golden)
            self.assertEqual(0, experience.main([str(self.folder)]))
        self.write(self.golden[:2], "late-00000.jsonl.part")
        self.assertEqual(1, len(experience.summary([self.folder])["unfinishedOrSetAside"]))


if __name__ == "__main__":
    unittest.main()
