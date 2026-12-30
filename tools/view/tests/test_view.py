"""Synthetic test segments never ship to Pages."""

import gzip, io, json, sys, tempfile, threading, unittest, urllib.request, zipfile
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import recording as r, relay, publish, local


def segment(n=0):
    p = dict(
        name="Kindred",
        dimension="overworld",
        x=1,
        y=2,
        z=3,
        yaw=10,
        pitch=5,
        health=20,
        food=19,
        xp=0,
        armor=0,
        day=3,
        rain=False,
        eye=3.62,
        hand="air",
        inventory=[],
        nearby=[],
    )
    v = dict(
        dimension="overworld", x=0, y=0, z=0, size=2, cells=[2, 2, 2, 2, 1, 1, 1, 1]
    )
    f = dict(
        tick=n * 200, time=1, players=[p], dropped=0, events=[], terrain={"Kindred": v}
    )
    s = dict(
        version=1,
        sequence=n,
        goal="DRAGON",
        profile="standard",
        budget=10000,
        complete=False,
        palette=["unknown", "air", "stone"],
        frames=[f, dict(f, tick=n * 200 + 5, terrain={"Kindred": [3, 1]})],
    )
    return s


def zipdata(entries):
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w") as z:
        for k, v in entries.items():
            z.writestr(k, v)
    return out.getvalue()


META = dict(run="10", seed="101", attempt=1, batch="unit", sha="a" * 40)


class RecordingTests(unittest.TestCase):
    def test_round_trip(self):
        s = segment()
        s["frames"][1]["players"] = [
            dict(
                s["frames"][0]["players"][0],
                dimension="the_nether",
                yaw=75,
                x=12,
                inventory=[dict(type="iron_ingot", count=3, slot=2)],
            )
        ]
        s["frames"][1]["terrain"] = {}
        self.assertEqual(r.decode(r.encode(s)), s)

    def test_corruption(self):
        for blob in (
            b"bad",
            gzip.compress(b" " * 12000001),
            r.encode(dict(segment(), version=2)),
            r.encode(dict(segment(), frames=[])),
            r.encode(dict(segment(), sequence=3)),
            r.encode(dict(segment(), complete=True)),
        ):
            with self.assertRaises((OSError, ValueError)):
                r.decode(blob)

    def test_no_passthrough(self):
        s = segment()
        s["frames"][0]["players"][0]["prompt"] = "private"
        with self.assertRaises(ValueError):
            r.decode(r.encode(s))
        s = segment()
        s["frames"][1]["terrain"]["Kindred"][0] = 999999
        with self.assertRaises(ValueError):
            r.decode(r.encode(s))

    def test_seek_index(self):
        m = r.identity(**META)
        with tempfile.TemporaryDirectory() as root:
            out = r.export(Path(root), m, [r.encode(segment(i)) for i in [0, 2]])
            self.assertEqual(out["gaps"], 1)
            self.assertFalse(out["complete"])
            self.assertEqual(m["parts"], [[0, 0, 5], [2, 400, 405]])
            self.assertNotIn("parts", out)

    def test_archive(self):
        with tempfile.TemporaryDirectory() as root:

            def load(path):
                return list(
                    publish.archive(
                        Path(root),
                        r.identity(**META),
                        zipdata({path: r.encode(segment())}),
                    )
                )

            self.assertEqual(load("101/0.json.gz")[0]["last"], 5)
            for name in [
                "../0.json.gz",
                "999/0.json.gz",
                "101/secret.txt",
                "/root/101/0.json.gz",
            ]:
                with self.assertRaises(ValueError):
                    load(name)

    def test_local(self):
        with tempfile.TemporaryDirectory() as tmp:
            batch = Path(tmp) / "probe"
            source = batch / "101/view"
            dest = Path(tmp) / "dest"
            source.mkdir(parents=True)
            for i in [0, 1, 2]:
                (source / f"{i}.json.gz").write_bytes(r.encode(segment(i)))
            for _ in range(2):
                (key,) = local.add(batch, dest)
            self.assertEqual(len(json.loads((dest / "index.json").read_bytes())), 1)
            self.assertEqual(
                json.loads((dest / key / "manifest.json").read_bytes())["last"], 405
            )
            self.assertFalse((dest / key / "auth").exists())

    def test_real_incident(self):
        path = next((publish.ROOT / "docs/evidence/eval").rglob("replay.snbt"))
        d = json.loads(path.with_suffix(".json").read_text())
        with tempfile.TemporaryDirectory() as tmp:
            m = publish.snapshot(
                Path(tmp), dict(r.identity(**META), created=0), d, path.read_text()
            )
            self.assertEqual(m["profile"], "snapshot")
            self.assertFalse(m["complete"])
            self.assertNotIn(
                "memory",
                gzip.decompress(
                    (Path(tmp) / m["id"] / "0.json.gz").read_bytes()
                ).decode(),
            )


class RelayTests(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        for k, v in [("ROOT", Path(folder.name)), ("KEY", "a" * 40), ("SESSIONS", {})]:
            field = patch.object(relay, k, v)
            field.start()
            self.addCleanup(field.stop)
        self.server = relay.ThreadingHTTPServer(("127.0.0.1", 0), relay.Handler)
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.server_close)
        self.addCleanup(self.server.shutdown)

    def request(self, path, body=None, key="x"):
        req = urllib.request.Request(
            "http://127.0.0.1:%s/" % self.server.server_port + path,
            body,
            {"Authorization": "Bearer " + key},
        )
        with urllib.request.urlopen(req, timeout=5) as res:
            return res.read()

    def test_live(self):
        ticket = json.loads(
            self.request("register", json.dumps(META).encode(), relay.KEY)
        )["token"]
        path = "append/10-1-101"
        for i in (0, 0, 2):
            self.request(path, r.encode(segment(i)), ticket)
        self.assertEqual(json.loads(self.request("index.json"))[0]["gaps"], 1)
        with self.assertRaises(urllib.error.HTTPError):
            self.request(path, r.encode(segment(1)), ticket)
        relay.SESSIONS.clear()
        relay.refresh()
        self.assertEqual(r.decode(self.request("10-1-101/2.json.gz")), segment(2))
        relay.SESSIONS["10-1-101"]["received"] = 0
        relay.clean()
        self.assertEqual(json.loads(self.request("index.json")), [])

    def test_finished_recording_and_quota(self):
        ticket = relay.issue(META)
        s = segment()
        s.update(complete=True, budget=5)
        with patch.object(relay, "QUOTA", 10), self.assertRaises(ValueError):
            relay.push("10-1-101", ticket, r.encode(s))
        relay.push("10-1-101", ticket, r.encode(s))
        info = json.loads(self.request("index.json"))[0]
        self.assertTrue(info["complete"])
        self.assertFalse(info["live"])
        self.assertNotIn("token", info)
        with self.assertRaises(ValueError):
            relay.push("10-1-101", ticket, r.encode(segment(1)))

    def test_authorization(self):
        with self.assertRaises(urllib.error.HTTPError):
            self.request("register", json.dumps(META).encode())
        token = relay.issue(META)
        for path in ["10-1-101/auth", "../auth", "10-1-101/../auth"]:
            with self.assertRaises(urllib.error.HTTPError):
                self.request(path)
        with self.assertRaises(ValueError):
            relay.issue(META)
        with self.assertRaises(ValueError):
            relay.push("10-1-101", "bad", r.encode(segment()))
        relay.issue(dict(META, seed="202"))
        with self.assertRaises(ValueError):
            relay.push("10-1-202", token, r.encode(segment()))

    def test_status_codes_headers_healthz_and_auth_mode(self):
        # Unauthorized /register returns 401
        with self.assertRaises(urllib.error.HTTPError) as ctx:
            self.request("register", json.dumps(META).encode(), "wrong")
        self.assertEqual(ctx.exception.code, 401)
        # HEAD /healthz and GET /healthz succeed with security headers
        req = urllib.request.Request(
            f"http://127.0.0.1:{self.server.server_port}/healthz", method="HEAD"
        )
        with urllib.request.urlopen(req, timeout=5) as res:
            self.assertEqual(res.status, 200)
            self.assertEqual(res.headers.get("X-Content-Type-Options"), "nosniff")
            self.assertEqual(res.headers.get("Referrer-Policy"), "no-referrer")
            self.assertEqual(
                res.headers.get("Cross-Origin-Resource-Policy"), "cross-origin"
            )
            self.assertEqual(res.read(), b"")
        token = relay.issue(META)
        auth_mode = (relay.ROOT / "10-1-101" / "auth").stat().st_mode & 0o777
        self.assertEqual(auth_mode, 0o600)
        # Wrong bearer token on /append -> 401 before body processing
        with self.assertRaises(urllib.error.HTTPError) as ctx:
            self.request("append/10-1-101", b"x", "badtoken")
        self.assertEqual(ctx.exception.code, 401)
        # Unknown session -> 404
        with self.assertRaises(urllib.error.HTTPError) as ctx:
            self.request("append/999-1-101", b"x", token)
        self.assertEqual(ctx.exception.code, 404)
        # Oversized /register -> 413
        with self.assertRaises(urllib.error.HTTPError) as ctx:
            self.request("register", b"{" + b" " * 1024 + b"}", relay.KEY)
        self.assertEqual(ctx.exception.code, 413)
        # Complete session rejects subsequent append with 409
        done = segment()
        done.update(complete=True, budget=5)
        self.request("append/10-1-101", r.encode(done), token)
        with self.assertRaises(urllib.error.HTTPError) as ctx:
            self.request("append/10-1-101", r.encode(segment(1)), token)
        self.assertEqual(ctx.exception.code, 409)

    def test_empty_session_and_corrupt_refresh_cleanup(self):
        relay.issue(META)
        relay.SESSIONS["10-1-101"]["received"] -= relay.EMPTY_SESSION_SECONDS + 10
        relay.clean()
        self.assertNotIn("10-1-101", relay.SESSIONS)
        # Corrupt manifest and stale tmp file should not crash refresh()
        corrupt = relay.ROOT / "99-1-101"
        corrupt.mkdir(parents=True)
        (corrupt / "manifest.json").write_text("{not json")
        stale_tmp = relay.ROOT / "stale.tmp"
        stale_tmp.write_text("leftover")
        import os, time

        old = time.time() - 7200
        os.utime(stale_tmp, (old, old))
        relay.refresh()
        self.assertFalse(stale_tmp.exists())
        self.assertNotIn("99-1-101", relay.SESSIONS)

    def test_zip_compression_ratio_and_bounded_read(self):
        bomb = zipdata({"101/0.json.gz": b"0" * 500_000})
        with tempfile.TemporaryDirectory() as root:
            with zipfile.ZipFile(io.BytesIO(bomb)) as z:
                # Directly confirm read_member enforces hard byte ceiling
                info = z.infolist()[0]
                with self.assertRaises(ValueError):
                    publish.read_member(z, info, limit=1024)
            # Confirm high-ratio compressed member fails members()
            ratio_buf = io.BytesIO()
            with zipfile.ZipFile(ratio_buf, "w", compression=zipfile.ZIP_DEFLATED) as z:
                z.writestr("101/0.json.gz", b"A" * 3_000_000)
            with zipfile.ZipFile(io.BytesIO(ratio_buf.getvalue())) as z:
                with self.assertRaises(ValueError):
                    publish.members(z)

    def test_send_stops_on_permanent_http_error(self):
        import send

        with tempfile.TemporaryDirectory() as tmp:
            d = Path(tmp)
            ticket = d / "ticket"
            ticket.write_text(json.dumps(["10-1-101", "scoped"]))
            ticket.with_suffix(".done").write_text("")
            (d / "0.json.gz").write_bytes(r.encode(segment(0)))
            err = urllib.error.HTTPError("http://x", 401, "unauth", {}, None)
            with (
                patch.object(sys, "argv", ["send.py", "follow", str(ticket), str(d)]),
                patch.object(send, "post", side_effect=err) as mock_post,
            ):
                send.main()
            self.assertEqual(mock_post.call_count, 1)
            self.assertFalse(ticket.exists())

    def test_eval_environment_strips_view_master(self):
        import importlib.util

        spec = importlib.util.spec_from_file_location(
            "eval_run", publish.ROOT / "tools/eval/run.py"
        )
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        with patch.dict("os.environ", {"VIEW_MASTER": "supersecret", "KINDRED_VIEW": "standard"}):
            env = mod.environment("goal=dragon; strategist=off; voice=off")
        self.assertNotIn("VIEW_MASTER", env)
        self.assertNotIn("KINDRED_VIEW", env)
