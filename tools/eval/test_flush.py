"""F-22c158a's harness against a stand-in server: a flush answered, one that hangs, one the run's stop cut off, and the counts."""
import contextlib, importlib.util, io, json, socket, struct, tempfile, threading, time, unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("eval_flush", Path(__file__).with_name("flush.py"))
flush = importlib.util.module_from_spec(spec)
spec.loader.exec_module(flush)


class Stub:
    """Speaks RCON to one client: logs in with "pw", then answers each command as `answer(n)` says (None: never)."""

    def __init__(self, answer):
        self.answer, self.listen = answer, socket.create_server(("127.0.0.1", 0))
        self.port = self.listen.getsockname()[1]
        threading.Thread(target=self.serve, daemon=True).start()

    def serve(self):
        self.conn = self.listen.accept()[0]
        n = 0
        while (head := self.conn.recv(4)):
            body = b""
            while len(body) < struct.unpack("<i", head)[0]:
                body += self.conn.recv(4096)
            number, kind = struct.unpack("<ii", body[:8])
            if kind == 3:
                self.packet(number if body[8:-2] == b"pw" else -1, "")
                continue
            n += 1
            text = self.answer(n)
            if text == "close":
                return self.conn.close()
            if text is not None:
                self.packet(number, text)

    def packet(self, number, text):
        body = struct.pack("<ii", number, 0) + text.encode() + b"\0\0"
        data = struct.pack("<i", len(body)) + body
        self.conn.sendall(data[:3]); time.sleep(0.01); self.conn.sendall(data[3:])   # split, as TCP may


class FlushTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory(); self.addCleanup(self.dir.cleanup)
        self.folder = Path(self.dir.name); self.dumped = []

    def flush(self, answer, console="", **named):
        (self.folder / "console.txt").write_text(console)
        rcon = flush.Rcon(Stub(answer).port, "pw"); self.addCleanup(rcon.close)
        return flush.one_flush(rcon, self.folder, 1, dumper=lambda f, n, s: self.dumped.append(s), **named)

    def test_01_answered_and_a_wrong_password_refused(self):
        self.assertEqual(self.flush(lambda n: "Saving the game (this may take a moment!)Saved the game")["outcome"], "finished")
        self.assertEqual(self.dumped, [])
        with self.assertRaises(ConnectionError):
            flush.Rcon(Stub(lambda n: "").port, "wrong")

    def test_02_never_answered_is_hung_with_its_threads_dumped_on_the_way(self):
        record = self.flush(lambda n: None, dumps=(0.1, 0.2), hang=0.5)
        self.assertEqual(record["outcome"], "hung"); self.assertEqual(self.dumped, [0.1, 0.2])

    def test_03_the_server_gone_is_a_hang_by_the_watchdog_and_cut_off_by_its_own_stop(self):
        self.assertEqual(self.flush(lambda n: "close", "A single server tick took 60.00 seconds")["outcome"], "hung")
        self.assertEqual(self.flush(lambda n: "close", "Stopping server")["outcome"], "cut off")
        self.assertEqual(self.flush(lambda n: "close", "")["outcome"], "lost")

    def seed(self, name, outcomes, saved, stop=True, **info):
        f = self.folder / "b" / name; f.mkdir(parents=True)
        (f / "flushes.jsonl").write_text("".join(json.dumps({"n": i, "outcome": o, "seconds": 1.0}) + "\n" for i, o in enumerate(outcomes)))
        (f / "console.txt").write_text((flush.SAVED_ALL + "\n") * saved + (flush.STOPPING + "\n" + flush.SAVED_ALL if stop else ""))
        (f / "run.json").write_text(json.dumps({"ticksRun": 5, **info}))

    def report(self):
        with contextlib.redirect_stdout(io.StringIO()) as out:
            code = flush.report([self.folder / "b"])
        return code, out.getvalue()

    def test_04_the_report_counts_from_the_logs_and_fails_on_a_hang_or_a_disagreement(self):
        self.seed("1", ["finished"] * 3 + ["cut off"], 3)
        code, text = self.report()
        self.assertEqual(code, 0); self.assertIn("4 sent: 3 finished, 0 hung, 1 cut off", text)
        self.seed("2", ["finished", "hung"], 1, stop=False)
        code, text = self.report()
        self.assertEqual(code, 1); self.assertIn("4 finished, 1 hung", text)

    def test_05_a_finished_flush_the_console_does_not_show_disagrees(self):
        self.seed("1", ["finished"] * 3, 2)
        code, text = self.report()
        self.assertEqual(code, 1); self.assertIn("DISAGREES", text)

    def test_06_the_bound_is_exact(self):
        self.assertAlmostEqual(flush.bound(0, 1500), 1 - 0.05 ** (1 / 1500), places=9)
        self.assertAlmostEqual(flush.bound(1, 10), 0.39416, places=4)   # Clopper-Pearson, one-sided 95%

    def test_07_the_password_is_taken_out_of_every_kept_file(self):
        (self.folder / "server.properties").write_text("rcon.password=abc123\n")
        self.assertEqual(flush.cleared(self.folder, "abc123"), 1)
        self.assertNotIn("abc123", (self.folder / "server.properties").read_text())


if __name__ == "__main__":
    unittest.main()
