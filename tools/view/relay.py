"""Single process outbound-only ingestion. Put behind a TLS reverse proxy in production."""

import copy, hashlib, hmac, json, os, re, secrets, shutil, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from recording import LIMIT, check, decode, encode, extend, identity, save, summary

ROOT = Path(os.getenv("VIEW_STORE", "run/view-relay"))
HOURS = int(os.getenv("VIEW_RETENTION_HOURS", "72"))
LOCK = threading.RLock()
KEY = os.getenv("VIEW_MASTER", "")
QUOTA = int(os.getenv("VIEW_MAX_BYTES", "2000000000"))
SESSIONS = {}


def clean():
    with LOCK:
        for key, m in list(SESSIONS.items()):
            if m["received"] < time.time() - HOURS * 3600:
                del SESSIONS[key]
                shutil.rmtree(ROOT / key, ignore_errors=True)


def refresh():
    ROOT.mkdir(exist_ok=True, parents=True)
    for f in ROOT.glob("*/manifest.json"):
        m = json.loads(f.read_bytes())
        if m["id"] == f.parent.name:
            SESSIONS[m["id"]] = m
    clean()


def issue(m):
    info = identity(**m)
    key = info["id"]
    with LOCK:
        clean()
        check(key not in SESSIONS and len(SESSIONS) < 256)
        token = secrets.token_urlsafe(36)
        save(ROOT / key / "auth", hashlib.sha256(token.encode()).hexdigest().encode())
        info.update(received=time.time(), live=True)
        save(ROOT / key / "manifest.json", info)
        SESSIONS[key] = info
        return token


def push(key, token, body):
    with LOCK:
        old = SESSIONS[key]
        check(time.time() < old["received"] + 7 * 3600 and old["live"])
        check(
            hmac.compare_digest(
                (ROOT / key / "auth").read_text(),
                hashlib.sha256(token.encode()).hexdigest(),
            )
        )
        s = decode(body)
        clean_data = encode(s)
        path = ROOT / key / f"{s['sequence']}.json.gz"
        if path.exists():
            check(path.read_bytes() == clean_data)
            return
        check(
            sum(m.get("bytes", 0) for m in SESSIONS.values()) + len(clean_data) <= QUOTA
        )
        m = copy.deepcopy(old)
        extend(m, s, len(clean_data))
        m.update(received=time.time(), live=not s["complete"])
        save(path, clean_data)
        save(ROOT / key / "manifest.json", m)
        SESSIONS[key] = m


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(10)

    def log_message(self, *args):
        pass

    def reply(self, data, status=200):
        binary = isinstance(data, bytes)
        body = data if binary else json.dumps(data, separators=(",", ":")).encode()
        self.send_response(status)
        self.send_header(
            "Content-Type", "application/octet-stream" if binary else "application/json"
        )
        self.send_header(
            "Cache-Control", "public, max-age=3600" if binary else "no-store"
        )
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        path = self.path.split("?")[0]
        with LOCK:
            if path == "/index.json":
                data = [summary(m) for m in SESSIONS.values() if "parts" in m]
            else:
                match = re.fullmatch(
                    r"/([0-9-]+(?:r\d+)?)/(manifest\.json|\d{1,5}\.json\.gz)", path
                )
                if not match or match[1] not in SESSIONS:
                    return self.reply({}, 404)
                if match[2] == "manifest.json":
                    data = SESSIONS[match[1]]
                else:
                    try:
                        data = (ROOT / match[1] / match[2]).read_bytes()
                    except OSError:
                        return self.reply({}, 404)
        self.reply(data)

    def do_POST(self):
        try:
            n = int(self.headers.get("Content-Length", 0))
            check(0 < n <= LIMIT)
            token = self.headers["Authorization"]
            check(token.startswith("Bearer "))
            token = token[7:]
            if self.path == "/register":
                check(len(KEY) >= 32 and hmac.compare_digest(token, KEY) and n <= 1024)
                out = {"token": issue(json.loads(self.rfile.read(n)))}
            else:
                match = re.fullmatch(r"/append/([0-9-]+(?:r\d+)?)", self.path)
                check(match is not None)
                push(match[1], token, self.rfile.read(n))
                out = {}
        except Exception:
            self.close_connection = True
            return self.reply({}, 400)
        self.reply(out)


if __name__ == "__main__":
    check(len(KEY) >= 32 and 0 < HOURS <= 720)
    refresh()
    server = ThreadingHTTPServer((os.getenv("VIEW_BIND", "127.0.0.1"), 8787), Handler)
    server.timeout = 10
    while True:
        server.handle_request()
        clean()
